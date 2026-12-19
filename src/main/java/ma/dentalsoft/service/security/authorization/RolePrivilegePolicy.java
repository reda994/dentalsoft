package ma.dentalsoft.service.security.authorization;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import ma.dentalsoft.domain.enums.RoleType;

/** Enforce les limites de la matrice d'accès même lorsque plusieurs rôles sont associés. */
public final class RolePrivilegePolicy {
    private static final Set<String> ADMIN_ALLOWED_PRIVILEGES = Set.of(
            "AUTH_SESSION_MANAGE", "PROFILE_SELF_MANAGE", "USER_MANAGE", "CABINET_MANAGE");

    private RolePrivilegePolicy() { }

    public static List<String> effectivePrivileges(Collection<RoleType> assignedRoles,
                                                    Collection<String> privileges) {
        if (privileges == null || privileges.isEmpty()) return List.of();
        var effective = new LinkedHashSet<>(privileges);
        if (assignedRoles != null && assignedRoles.contains(RoleType.ADMIN)) {
            effective.retainAll(ADMIN_ALLOWED_PRIVILEGES);
        }
        return List.copyOf(effective);
    }
}