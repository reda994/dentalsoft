package ma.dentalsoft.repository.api.security;

import java.util.List;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.users.Role;
import ma.dentalsoft.repository.api.CrudRepo;

public interface RoleRepo extends CrudRepo<Role, Long> {

    Role findByLibelle(String libelle);

    Role findByType(RoleType type);
    List<String> getPrivileges(Long roleId);
    /** Libellés métier destinés exclusivement aux vues et documents. */
    List<String> getPrivilegeLabels(Long roleId);

    void addPrivilege(Long roleId, String privilege);
    void removePrivilege(Long roleId, String privilege);
    boolean existsByLibelle(String libelle);

    List<Role> findRolesByUtilisateurId(Long utilisateurId);

    // à ajouter dans RoleRepository (repository layer)
    void assignRoleToUser(Long utilisateurId, Long roleId);
    void removeRoleFromUser(Long utilisateurId, Long roleId);
}
