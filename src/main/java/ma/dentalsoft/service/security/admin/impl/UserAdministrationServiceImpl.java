package ma.dentalsoft.service.security.admin.impl;

import java.util.List;
import java.util.Set;
import java.util.EnumSet;
import java.util.Comparator;
import java.util.stream.Collectors;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.users.*;
import ma.dentalsoft.dto.security.admin.*;
import ma.dentalsoft.repository.api.security.RoleRepo;
import ma.dentalsoft.repository.api.security.UserRepo;
import ma.dentalsoft.service.security.admin.api.UserAdministrationService;
import ma.dentalsoft.service.security.authorization.api.AuthorizationService;
import ma.dentalsoft.service.security.authentication.api.PasswordEncoder;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;

public final class UserAdministrationServiceImpl implements UserAdministrationService {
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
                || r.roles()==null || r.roles().isEmpty() || r.roles().contains(null))
            throw new ServiceException("Nom, prénom, email, login et au moins un rôle sont obligatoires");
        if (r.roles().contains(RoleType.ADMIN) && r.roles().size()>1)
            throw new ServiceException("Le rôle administrateur ne peut pas être associé à des rôles patients ou cliniques");
        if (!r.email().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new ServiceException("Adresse email invalide");
        if (creating && (r.password()==null || r.password().length()<8)) throw new ServiceException("Le mot de passe doit contenir au moins 8 caractères");
        if (!blank(r.password()) && r.password().length()<8) throw new ServiceException("Le mot de passe doit contenir au moins 8 caractères");
        if (r.roles().contains(RoleType.MEDECIN) && (blank(r.specialite()) || blank(r.numeroOrdre()))) throw new ServiceException("La spécialité et le numéro d'ordre du médecin sont obligatoires");
        if (r.roles().contains(RoleType.SECRETAIRE) && blank(r.poste())) throw new ServiceException("Le poste de la secrétaire est obligatoire");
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
        if (u instanceof Staff s) { if(r.fonction()!=null)s.setFonction(clean(r.fonction()));if(r.matricule()!=null)s.setMatricule(clean(r.matricule()));if(r.dateRecrutement()!=null)s.setDateRecrutement(r.dateRecrutement());if(r.salaire()!=null)s.setSalaire(r.salaire());if(r.prime()!=null)s.setPrime(r.prime());if(r.soldeConge()!=null)s.setSoldeConge(r.soldeConge()); }
        if (u instanceof Medecin m) { m.setSpecialite(clean(r.specialite())); m.setNumeroOrdre(clean(r.numeroOrdre())); m.setGrade(clean(r.grade())); }
        if (u instanceof Secretaire s) { s.setPoste(clean(r.poste())); s.setNiveauEtude(clean(r.niveauEtude())); s.setLangues(clean(r.langues())); }
        if (u instanceof Admin a) { if(r.niveauAcces()!=null)a.setNiveauAcces(clean(r.niveauAcces())==null?"ADMIN":r.niveauAcces());if(r.perimetreAdministration()!=null)a.setPerimetreAdministration(clean(r.perimetreAdministration()));if(r.dateNomination()!=null)a.setDateNomination(r.dateNomination()); }
    }
    private UserAccountDto toDto(Utilisateur u) {
        Set<RoleType> assigned=roles.findRolesByUtilisateurId(u.getId()).stream().map(Role::getType).collect(Collectors.toCollection(()->EnumSet.noneOf(RoleType.class)));
        var fields=users.findProfessionalFields(u.getId());
        return new UserAccountDto(u.getId(),u.getNom(),u.getPrenom(),u.getLogin(),u.getEmail(),u.getTel(),u.getCin(),Set.copyOf(assigned),Boolean.TRUE.equals(u.getActif()),fields.get("fonction"),fields.get("matricule"),fields.get("specialite"),fields.get("numero_ordre"),fields.get("grade_medecin"),fields.get("poste_secretaire"),fields.get("niveau_etude"),fields.get("langues"),fields.get("niveau_acces"),fields.get("perimetre_administration"));
    }
    private String clean(String s) { return s==null||s.isBlank()?null:s.trim(); }
    private boolean blank(String s) { return s==null||s.isBlank(); }
}
