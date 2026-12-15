package ma.dentalsoft.service.security.authorization.api;

import ma.dentalsoft.dto.security.authentication.UserPrincipal;

public interface AuthorizationService {
    UserPrincipal requirePrivilege(String privilegeCode);
    UserPrincipal requireAuthenticated();
    boolean hasPrivilege(String privilegeCode);
}
