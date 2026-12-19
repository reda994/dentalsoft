package ma.dentalsoft.service.security.authentication.impl;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import ma.dentalsoft.domain.users.*;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.security.authentication.*;
import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.repository.api.security.RoleRepo;
import ma.dentalsoft.repository.api.security.UserRepo;
import ma.dentalsoft.service.security.authentication.api.AuthService;
import ma.dentalsoft.service.security.authentication.api.LoginFormValidator;
import ma.dentalsoft.service.security.authentication.api.PasswordEncoder;
import ma.dentalsoft.service.security.authentication.api.PasswordPolicy;
import ma.dentalsoft.service.security.authorization.RolePrivilegePolicy;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.shared.consoleLog.ConsoleLogger;

@Data @RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepo userDao;
    private final RoleRepo roleDao;
    private final LoginFormValidator validator;
    private final PasswordEncoder passwordEncoder;
    private volatile UserPrincipal currentPrincipal;

    /**
     * Exécute le processus complet d'authentification et construit une session
     * sans exposer le mot de passe de l'utilisateur.
     *
     * @param request login et mot de passe saisis
     * @return succès avec un {@link UserPrincipal}, ou échec avec ses messages
     */
    @Override
    public AuthResult authenticate(AuthRequest request) {
        ConsoleLogger.info("Call for Authentification Service ...");

        // Étape 1 : valider le format des données avant tout accès à la base.
        Map<String, String> errors = validator.validate(request);

        if (!errors.isEmpty()) {

            ConsoleLogger.warn("Form Validation Failed");
            ConsoleLogger.error("Form contains Errors : " + errors.values().toString());
            return AuthResult.failure("Formulaire invalide", errors);
        }

        // Étape 2 : normaliser le login puis rechercher le compte correspondant.
        var normalizedLogin = request.login().trim();
        Utilisateur user = userDao.findByLogin(normalizedLogin);
        if (user == null) {
            ConsoleLogger.warn("Authentification refusée : identifiants incorrects");
            return AuthResult.failure("Login ou mot de passe incorrect");
        }

        // Étape 3 : comparer le mot de passe saisi avec le hash BCrypt stocké.
        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                user.getMotDePasse()
        );
        if (!passwordMatches) {
            ConsoleLogger.warn("Authentification refusée : identifiants incorrects");
            return AuthResult.failure("Login ou mot de passe incorrect");
        }
        if (!Boolean.TRUE.equals(user.getActif())) {
            ConsoleLogger.warn("Authentification refusée : identifiants incorrects");
            return AuthResult.failure("Login ou mot de passe incorrect");
        }

        // Étape 4 : récupérer et valider le rôle nécessaire à l'autorisation.
        var role = user.getRole();
        if (role == null) {
            var roles = roleDao.findRolesByUtilisateurId(user.getId());
            role = roles.isEmpty() ? null : roles.get(0);
            user.setRole(role);
        }
        if (role == null || role.getType() == null) {
            ConsoleLogger.error("Authentification refusée : aucun rôle valide pour l'utilisateur");
            return AuthResult.failure("Compte sans rôle actif. Contactez un administrateur.");
        }

        // Étape 5 : charger les privilèges du rôle s'ils ne sont pas déjà présents.
        List<Role> assignedRoles = roleDao.findRolesByUtilisateurId(user.getId());
        if (assignedRoles.isEmpty()) assignedRoles = List.of(role);
        var privilegeSet = new java.util.LinkedHashSet<String>();
        for (Role assignedRole : assignedRoles) {
            List<String> rolePrivileges = roleDao.getPrivileges(assignedRole.getId());
            if (rolePrivileges != null) privilegeSet.addAll(rolePrivileges);
        }
        List<String> privileges = RolePrivilegePolicy.effectivePrivileges(
                assignedRoles.stream().map(Role::getType).toList(), privilegeSet);
        if (!privileges.contains("AUTH_SESSION_MANAGE"))
            return AuthResult.failure("Login ou mot de passe incorrect");

        // Étape 6 : conserver la connexion précédente puis horodater la session courante.
        var previousLogin = user.getLastLoginDate();
        var sessionStartedAt = LocalDateTime.now();
        user.setLastLoginDate(sessionStartedAt);
        userDao.update(user);

        // Étape 7 : créer une représentation de session ne contenant aucun mot de passe.
        UserPrincipal principal = new UserPrincipal(
                user.getId(),
                user.getNom(),
                user.getEmail(),
                user.getLogin(),
                role.getType(),
                user.getSexe(),
                List.copyOf(privileges),
                previousLogin,
                sessionStartedAt,
                assignedRoles.stream().map(Role::getType).distinct().toList()
        );

        // Étape 8 : retourner le résultat d'authentification au contrôleur.
        ConsoleLogger.info("Authentification réussie ^_^");
        currentPrincipal = principal;
        SessionManager.setSession(principal);
        return AuthResult.success(principal);
    }

    @Override public void logout() {
        currentPrincipal = null;
        SessionManager.clear();
        ConsoleLogger.info("Session utilisateur terminée");
    }

    @Override public UserPrincipal getCurrentPrincipal() {
        return currentPrincipal != null && SessionManager.isAuthenticated() ? currentPrincipal : null;
    }

    @Override public UserProfileDto getCurrentProfile() {
        var user = requireCurrentUser();
        return toProfile(user);
    }

    @Override public UserProfileDto updateCurrentProfile(UserProfileUpdateRequest request) {
        if (request == null || request.nom() == null || request.nom().isBlank()
                || request.prenom() == null || request.prenom().isBlank()) {
            throw new ServiceException("Le nom et le prénom sont obligatoires");
        }
        if (request.email() == null || request.email().isBlank()) throw new ServiceException("L'adresse email est obligatoire");
        String email = request.email().trim();
        if (request.nom().trim().length() > 100 || request.prenom().trim().length() > 100)
            throw new ServiceException("Le nom et le prénom ne peuvent pas dépasser 100 caractères");
        if (email.length() > 190 || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ServiceException("Adresse email invalide");
        }
        if (request.adresse() != null && request.adresse().trim().length() > 255)
            throw new ServiceException("L'adresse ne peut pas dépasser 255 caractères");
        if (request.telephone() != null && request.telephone().trim().length() > 30)
            throw new ServiceException("Le téléphone ne peut pas dépasser 30 caractères");
        if (request.cin() != null && request.cin().trim().length() > 30)
            throw new ServiceException("Le CIN ne peut pas dépasser 30 caractères");
        if (request.dateNaissance() != null && request.dateNaissance().isAfter(java.time.LocalDate.now()))
            throw new ServiceException("La date de naissance ne peut pas être dans le futur");
        if (request.avatar() != null && request.avatar().trim().length() > 500)
            throw new ServiceException("Le chemin de l'avatar ne peut pas dépasser 500 caractères");
        var user = requireCurrentUser();
        user.setNom(request.nom().trim()); user.setPrenom(clean(request.prenom()));
        user.setEmail(clean(request.email())); user.setAdresse(clean(request.adresse()));
        user.setCin(clean(request.cin())); user.setTel(clean(request.telephone()));
        user.setSexe(request.sexe()); user.setDateNaissance(request.dateNaissance());
        user.setAvatar(clean(request.avatar()));
        if (!userDao.update(user)) throw new ServiceException("Le profil n'a pas été modifié");
        currentPrincipal = new UserPrincipal(user.getId(), user.getNom(), user.getEmail(),
                user.getLogin(), currentPrincipal.role(), user.getSexe(), currentPrincipal.privileges(),
                currentPrincipal.previousLoginAt(), currentPrincipal.sessionStartedAt(), currentPrincipal.roles());
        SessionManager.setSession(currentPrincipal);
        return toProfile(user);
    }

    @Override public void changePassword(PasswordChangeRequest request) {
        if (request == null) throw new ServiceException("Les mots de passe sont obligatoires");
        var user = requireCurrentUser();
        if (!passwordEncoder.matches(request.oldPassword(), user.getMotDePasse())) {
            throw new ServiceException("L'ancien mot de passe est incorrect");
        }
        String passwordError = PasswordPolicy.validationError(request.newPassword());
        if (passwordError != null) throw new ServiceException(passwordError);
        if (!request.newPassword().equals(request.newPasswordConfirmation())) {
            throw new ServiceException("La confirmation du nouveau mot de passe est différente");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getMotDePasse())) {
            throw new ServiceException("Le nouveau mot de passe doit être différent de l'ancien");
        }
        user.setMotDePasse(passwordEncoder.encode(request.newPassword()));
        if (!userDao.update(user)) throw new ServiceException("Le mot de passe n'a pas été modifié");
    }

    private Utilisateur requireCurrentUser() {
        var principal = currentPrincipal;
        if (principal == null || !SessionManager.isAuthenticated()) throw new ServiceException("Aucune session utilisateur active");
        boolean mayManageProfile = roleDao.findRolesByUtilisateurId(principal.id()).stream()
                .anyMatch(role -> roleDao.getPrivileges(role.getId()).contains("PROFILE_SELF_MANAGE"));
        if (!mayManageProfile)
            throw new ServiceException("Accès refusé : privilège PROFILE_SELF_MANAGE requis");
        var user = userDao.findById(principal.id());
        if (user == null || !Boolean.TRUE.equals(user.getActif())) {
            logout();
            throw new ServiceException("La session utilisateur n'est plus valide");
        }
        return user;
    }

    private UserProfileDto toProfile(Utilisateur user) {
        var details = professionalDetails(user);
        var labels = new java.util.LinkedHashSet<String>();
        var assignedRoles = currentPrincipal == null ? List.<Role>of() : roleDao.findRolesByUtilisateurId(user.getId());
        for (Role role : assignedRoles) labels.addAll(roleDao.getPrivilegeLabels(role.getId()));
        var privilegeLabels = List.copyOf(labels);
        var userRoles = assignedRoles.stream().map(Role::getType).distinct().toList();
        return new UserProfileDto(user.getId(), user.getNom(), user.getPrenom(), user.getEmail(),
                user.getAdresse(), user.getCin(), user.getTel(), user.getSexe(), user.getLogin(),
                user.getDateNaissance(), user.getAvatar(),
                currentPrincipal == null ? null : currentPrincipal.role(),
                userRoles,
                currentPrincipal == null ? user.getLastLoginDate() : currentPrincipal.previousLoginAt(),
                currentPrincipal == null ? null : currentPrincipal.sessionStartedAt(),
                privilegeLabels,
                java.util.Collections.unmodifiableMap(new LinkedHashMap<>(details)));
    }

    private Map<String, String> professionalDetails(Utilisateur user) {
        var details = new LinkedHashMap<String, String>();
        if (user instanceof Staff staff) {
            put(details, "Matricule", staff.getMatricule());
            put(details, "Fonction", staff.getFonction());
            put(details, "Date de recrutement", staff.getDateRecrutement());
            put(details, "Solde de congé", staff.getSoldeConge());
            put(details, "Compte staff actif", staff.getActif());
        }
        if (user instanceof Medecin medecin) {
            put(details, "Spécialité", medecin.getSpecialite());
            put(details, "Numéro d'ordre", medecin.getNumeroOrdre());
            put(details, "Grade", medecin.getGrade());
        } else if (user instanceof Secretaire secretaire) {
            put(details, "Poste", secretaire.getPoste());
            put(details, "Niveau d'étude", secretaire.getNiveauEtude());
            put(details, "Langues", secretaire.getLangues());
        } else if (user instanceof Admin admin) {
            put(details, "Niveau d'accès", admin.getNiveauAcces());
            put(details, "Périmètre d'administration", admin.getPerimetreAdministration());
            put(details, "Date de nomination", admin.getDateNomination());
        }
        return details;
    }

    private void put(Map<String, String> target, String label, Object value) {
        target.put(label, value == null ? "Non renseigné" : value.toString());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}
