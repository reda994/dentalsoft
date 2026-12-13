package ma.dentalsoft.service.clinical;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.service.shared.ServiceException;

public final class ClinicalAccess {
    private ClinicalAccess() {}

    public static UserPrincipal require(String privilege) {
        UserPrincipal principal = SessionManager.getSession();
        if (principal == null) throw new ServiceException("Une session médecin est requise");
        if (principal.role() != RoleType.MEDECIN || !SessionManager.hasPrivilege(privilege))
            throw new ServiceException("Accès clinique refusé");
        return principal;
    }
}
