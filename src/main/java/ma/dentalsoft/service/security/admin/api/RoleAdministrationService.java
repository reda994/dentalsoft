package ma.dentalsoft.service.security.admin.api;
import java.util.List;import java.util.Set;import ma.dentalsoft.dto.security.admin.RolePrivilegesDto;
public interface RoleAdministrationService {
    List<RolePrivilegesDto> listRoles();
    void updateRole(long roleId,String label,Set<String> privileges);
    void updatePrivileges(long roleId,Set<String> privileges);
}
