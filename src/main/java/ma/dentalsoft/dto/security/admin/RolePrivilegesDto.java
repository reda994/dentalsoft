package ma.dentalsoft.dto.security.admin;
import java.util.Set;import ma.dentalsoft.domain.enums.RoleType;
public record RolePrivilegesDto(Long id,String label,RoleType type,Set<String> privileges) {}
