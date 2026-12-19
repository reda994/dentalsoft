package ma.dentalsoft.service.security.admin.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.EnumSet;
import java.util.Comparator;
import java.util.stream.Collectors;
import java.util.regex.Pattern;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.users.*;
import ma.dentalsoft.dto.security.admin.*;
import ma.dentalsoft.repository.api.security.RoleRepo;
import ma.dentalsoft.repository.api.security.UserRepo;
import ma.dentalsoft.service.security.admin.api.UserAdministrationService;
import ma.dentalsoft.service.security.authorization.api.AuthorizationService;
import ma.dentalsoft.service.security.authentication.api.PasswordEncoder;
import ma.dentalsoft.service.security.authentication.api.PasswordPolicy;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;

public final class UserAdministrationServiceImpl implements UserAdministrationService {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern LOGIN = Pattern.compile("^[A-Za-z0-9._-]+$");
    private final UserRepo users; private final RoleRepo roles; private final PasswordEncoder passwords;
    private final JdbcTransactionManager transactions; private final AuthorizationService authorization;
    public UserAdministrationServiceImpl(UserRepo users, RoleRepo roles, PasswordEncoder passwords,
            JdbcTransactionManager transactions, AuthorizationService authorization) {
        this.users=users; this.roles=roles; this.passwords=passwords; this.transactions=transactions; this.authorization=authorization;
    }
    @Override public List<UserAccountDto> listAccounts() {
        authorization.requirePrivilege("USER_MANAGE");
        return users.findAll().stream().map(this::toDto).toList();
    }
    @Override public UserAccountDto create(UserAccountRequest r) {
        authorization.requirePrivilege("USER_MANAGE"); validate(r, true);
        return transactions.execute(() -> {
            Role primaryRole = primaryRole(r.roles());
            Utilisateur user = toUser(r, primaryRole);
            user.setMotDePasse(passwords.encode(r.password())); user.setActif(r.actif());
            Utilisateur saved = users.save(user);
            synchronizeRolesAndProfiles(saved.getId(), r);
            return toDto(users.findById(saved.getId()));
        });
    }
    @Override public UserAccountDto update(UserAccountRequest r) {
        authorization.requirePrivilege("USER_MANAGE"); validate(r, false);
        return transactions.execute(() -> {
            Utilisateur old = users.findById(r.id());
            if (old == null) throw new ServiceException("Compte utilisateur introuvable");
            Role primaryRole = primaryRole(r.roles());
            List<Role> oldRoles = roles.findRolesByUtilisateurId(old.getId());
            boolean wasAdmin = oldRoles.stream().anyMatch(x -> x.getType()==RoleType.ADMIN);
            if (Boolean.TRUE.equals(old.getActif()) && wasAdmin
                    && (!r.actif() || !r.roles().contains(RoleType.ADMIN)) && users.countActiveAdministratorsForUpdate()<=1)
                throw new ServiceException("Impossible de retirer le rôle du dernier administrateur actif");
            Set<RoleType> desiredTypes = r.roles();
            for (Role oldRole : oldRoles) if (!desiredTypes.contains(oldRole.getType())) roles.removeRoleFromUser(old.getId(), oldRole.getId());
            apply(old, r); old.setRole(primaryRole); old.setActif(r.actif());
            if (r.password() != null && !r.password().isBlank()) old.setMotDePasse(passwords.encode(r.password()));
            if (!users.update(old)) throw new ServiceException("Le compte n'a pas été modifié");
            synchronizeRolesAndProfiles(old.getId(), r);
            return toDto(users.findById(old.getId()));
        });
    }
    @Override public void setActive(long userId, boolean active) {
        authorization.requirePrivilege("USER_MANAGE");
        transactions.execute(() -> {
            Utilisateur user = users.findById(userId);
            if (user == null) throw new ServiceException("Compte utilisateur introuvable");
            boolean isAdmin = roles.findRolesByUtilisateurId(userId).stream().anyMatch(r -> r.getType()==RoleType.ADMIN);
            if (!active && Boolean.TRUE.equals(user.getActif()) && isAdmin
                    && users.countActiveAdministratorsForUpdate() <= 1) {
                throw new ServiceException("Impossible de désactiver le dernier administrateur actif");
            }
            user.setActif(active);
            if (!users.update(user)) throw new ServiceException("L'état du compte n'a pas été modifié");
            return null;
        });
    }
    private void validate(UserAccountRequest r, boolean creating) {
        if (r==null || blank(r.nom()) || blank(r.prenom()) || blank(r.email()) || blank(r.login())
                || r.roles()==null || r.roles().isEmpty() || r.roles().stream().anyMatch(java.util.Objects::isNull))
            throw new ServiceException("Nom, prénom, email, login et au moins un rôle sont obligatoires");
        String login = r.login().trim();
        String email = r.email().trim();
        if (login.length() < 3 || login.length() > 60 || login.chars().anyMatch(Character::isISOControl)
                || (!LOGIN.matcher(login).matches() && !EMAIL.matcher(login).matches()))
            throw new ServiceException("Login invalide : utilisez un identifiant ou une adresse email valide");
        if (email.length() > 190 || !EMAIL.matcher(email).matches()) throw new ServiceException("Adresse email invalide");
        if (creating || !blank(r.password())) {
            String passwordError = PasswordPolicy.validationError(r.password());
            if (passwordError != null) throw new ServiceException(passwordError);
        }
        if (r.roles().contains(RoleType.MEDECIN) && (blank(r.specialite()) || blank(r.numeroOrdre()))) throw new ServiceException("La spécialité et le numéro d'ordre du médecin sont obligatoires");
        if (r.roles().contains(RoleType.SECRETAIRE) && blank(r.poste())) throw new ServiceException("Le poste de la secrétaire est obligatoire");
        validateAmount(r.salaire(), "Le salaire");
        validateAmount(r.prime(), "La prime");
        if (r.soldeConge() != null && r.soldeConge() < 0) throw new ServiceException("Le solde de congés ne peut pas être négatif");
        if (r.dateRecrutement() != null && r.dateRecrutement().isAfter(LocalDate.now()))
            throw new ServiceException("La date de recrutement ne peut pas être dans le futur");
    }
    private Role primaryRole(Set<RoleType> roleTypes) {
        RoleType primaryType = roleTypes.stream().min(Comparator.comparingInt(Enum::ordinal)).orElseThrow();
        Role primary = roles.findByType(primaryType);
        if (primary == null) throw new ServiceException("Un des rôles demandés n'existe pas dans la base");
        return primary;
    }
    private void synchronizeRolesAndProfiles(Long userId, UserAccountRequest request) {
        for (RoleType type : request.roles()) {
            Role role = roles.findByType(type);
            if (role == null) throw new ServiceException("Un des rôles demandés n'existe pas dans la base");
            roles.assignRoleToUser(userId, role.getId());
            Utilisateur profile = toUser(request, role);
            profile.setId(userId);
            users.synchronizeProfessionalProfile(profile);
        }
    }
    private Utilisateur toUser(UserAccountRequest r, Role role) {
        Utilisateur u = switch(role.getType()) { case ADMIN -> new Admin(); case MEDECIN -> new Medecin(); case SECRETAIRE -> new Secretaire(); };
        apply(u,r); u.setRole(role); u.setActif(r.actif()); return u;
    }
    private void apply(Utilisateur u, UserAccountRequest r) {
        u.setNom(r.nom().trim()); u.setPrenom(r.prenom().trim()); u.setEmail(r.email().trim()); u.setLogin(r.login().trim());
        u.setTel(clean(r.telephone())); u.setCin(clean(r.cin())); if(r.sexe()!=null) u.setSexe(r.sexe());
        if (u instanceof Staff s) { s.setFonction(clean(r.fonction()));s.setMatricule(clean(r.matricule()));s.setDateRecrutement(r.dateRecrutement());s.setSalaire(r.salaire());s.setPrime(r.prime());s.setSoldeConge(r.soldeConge()==null?0:r.soldeConge()); }
        if (u instanceof Medecin m) { m.setSpecialite(clean(r.specialite())); m.setNumeroOrdre(clean(r.numeroOrdre())); m.setGrade(clean(r.grade())); }
        if (u instanceof Secretaire s) { s.setPoste(clean(r.poste())); s.setNiveauEtude(clean(r.niveauEtude())); s.setLangues(clean(r.langues())); }
        if (u instanceof Admin a) { a.setNiveauAcces(clean(r.niveauAcces())==null?"ADMIN":r.niveauAcces());a.setPerimetreAdministration(clean(r.perimetreAdministration()));a.setDateNomination(r.dateNomination()); }
    }
    private UserAccountDto toDto(Utilisateur u) {
        Set<RoleType> assigned=roles.findRolesByUtilisateurId(u.getId()).stream().map(Role::getType).collect(Collectors.toCollection(()->EnumSet.noneOf(RoleType.class)));
        var fields=users.findProfessionalFields(u.getId());
        return new UserAccountDto(u.getId(),u.getNom(),u.getPrenom(),u.getLogin(),u.getEmail(),u.getTel(),u.getCin(),Set.copyOf(assigned),Boolean.TRUE.equals(u.getActif()),fields.get("fonction"),fields.get("matricule"),fields.get("specialite"),fields.get("numero_ordre"),fields.get("grade_medecin"),fields.get("poste_secretaire"),fields.get("niveau_etude"),fields.get("langues"),fields.get("niveau_acces"),fields.get("perimetre_administration"),parseDate(fields.get("date_nomination")),parseDate(fields.get("date_recrutement")),parseAmount(fields.get("salaire")),parseAmount(fields.get("prime")),parseInteger(fields.get("solde_conge")));
    }
    private void validateAmount(BigDecimal amount, String label) {
        if (amount != null && (amount.signum() < 0 || amount.scale() > 2 || amount.precision() - amount.scale() > 10))
            throw new ServiceException(label + " doit être positif ou nul et limité à deux décimales");
    }
    private LocalDate parseDate(String value) { return value == null ? null : LocalDate.parse(value); }
    private BigDecimal parseAmount(String value) { return value == null ? null : new BigDecimal(value); }
    private Integer parseInteger(String value) { return value == null ? null : Integer.valueOf(value); }
    private String clean(String s) { return s==null||s.isBlank()?null:s.trim(); }
    private boolean blank(String s) { return s==null||s.isBlank(); }
}
