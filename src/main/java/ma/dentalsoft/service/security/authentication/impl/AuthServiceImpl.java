package ma.dentalsoft.service.security.authentication.impl;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.users.*;
import ma.dentalsoft.dto.security.authentication.*;
import ma.dentalsoft.repository.api.security.RoleRepo;
import ma.dentalsoft.repository.api.security.UserRepo;
import ma.dentalsoft.service.security.authentication.api.AuthService;
import ma.dentalsoft.service.security.authentication.api.LoginFormValidator;
import ma.dentalsoft.service.security.authentication.api.PasswordEncoder;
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

        // Étape 4 : récupérer et valider le rôle nécessaire à l'autorisation.
        var role = user.getRole();
        if (role == null) {
            var roles = roleDao.findRolesByUtilisateurId(user.getId());
            role = roles.isEmpty() ? null : roles.getFirst();
            user.setRole(role);
        }
        if (role == null || role.getType() == null) {
            ConsoleLogger.error("Authentification refusée : aucun rôle valide pour l'utilisateur");
            return AuthResult.failure("Compte sans rôle actif. Contactez un administrateur.");
        }

        // Étape 5 : charger les privilèges du rôle s'ils ne sont pas déjà présents.
        List<String> privileges = role.getPrivileges();
        if (privileges == null || privileges.isEmpty()) {
            privileges = roleDao.getPrivileges(role.getId());
            role.setPrivileges(privileges);
        }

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
                sessionStartedAt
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

    @Override public UserPrincipal getCurrentPrincipal() { return currentPrincipal; }

    @Override public UserProfileDto getCurrentProfile() {
        var user = requireCurrentUser();
        return toProfile(user);
    }

    @Override public UserProfileDto updateCurrentProfile(UserProfileUpdateRequest request) {
        if (request == null || request.nom() == null || request.nom().isBlank()) {
            throw new ServiceException("Le nom est obligatoire");
        }
        if (request.email() != null && !request.email().isBlank()
                && !request.email().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ServiceException("Adresse email invalide");
        }
        var user = requireCurrentUser();
        user.setNom(request.nom().trim()); user.setPrenom(clean(request.prenom()));
        user.setEmail(clean(request.email())); user.setAdresse(clean(request.adresse()));
        user.setCin(clean(request.cin())); user.setTel(clean(request.telephone()));
        user.setSexe(request.sexe()); user.setDateNaissance(request.dateNaissance());
        if (!userDao.update(user)) throw new ServiceException("Le profil n'a pas été modifié");
        currentPrincipal = new UserPrincipal(user.getId(), user.getNom(), user.getEmail(),
                user.getLogin(), currentPrincipal.role(), user.getSexe(), currentPrincipal.privileges(),
                currentPrincipal.previousLoginAt(), currentPrincipal.sessionStartedAt());
        SessionManager.setSession(currentPrincipal);
        return toProfile(user);
    }

    @Override public void changePassword(PasswordChangeRequest request) {
        if (request == null) throw new ServiceException("Les mots de passe sont obligatoires");
        var user = requireCurrentUser();
        if (!passwordEncoder.matches(request.oldPassword(), user.getMotDePasse())) {
            throw new ServiceException("L'ancien mot de passe est incorrect");
        }
        if (request.newPassword() == null || request.newPassword().length() < 8) {
            throw new ServiceException("Le nouveau mot de passe doit contenir au moins 8 caractères");
        }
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
        if (principal == null) throw new ServiceException("Aucune session utilisateur active");
        var user = userDao.findById(principal.id());
        if (user == null) throw new ServiceException("Utilisateur connecté introuvable");
        return user;
    }

    private UserProfileDto toProfile(Utilisateur user) {
        var details = professionalDetails(user);
        var privilegeLabels = List.<String>of();
        if (currentPrincipal != null && currentPrincipal.role() != null) {
            var role = roleDao.findByType(currentPrincipal.role());
            if (role != null) privilegeLabels = List.copyOf(roleDao.getPrivilegeLabels(role.getId()));
        }
        return new UserProfileDto(user.getId(), user.getNom(), user.getPrenom(), user.getEmail(),
                user.getAdresse(), user.getCin(), user.getTel(), user.getSexe(), user.getLogin(),
                user.getDateNaissance(), user.getAvatar(),
                currentPrincipal == null ? null : currentPrincipal.role(),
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
            put(details, "Salaire", staff.getSalaire() == null ? null : staff.getSalaire() + " DH");
            put(details, "Prime", staff.getPrime() == null ? null : staff.getPrime() + " DH");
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
