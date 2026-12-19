package ma.dentalsoft.service.security.authorization.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.service.security.authorization.api.AuthorizationService;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.repository.api.security.UserRepo;
import ma.dentalsoft.repository.api.security.RoleRepo;

public final class AuthorizationServiceImpl implements AuthorizationService {
    private final UserRepo users;
    private final RoleRepo roles;
    public AuthorizationServiceImpl(UserRepo users, RoleRepo roles) { this.users = users; this.roles = roles; }
    @Override public UserPrincipal requireAuthenticated() {
        UserPrincipal principal = SessionManager.getSession();
        if (principal == null) throw new ServiceException("Une session utilisateur est requise");
        var user = users.findById(principal.id());
        if (user == null || !Boolean.TRUE.equals(user.getActif())) {
            SessionManager.clear();
            throw new ServiceException("La session utilisateur n'est plus valide");
        }
        return principal;
    }
    @Override public UserPrincipal requirePrivilege(String code) {
        if (code == null || code.isBlank()) throw new ServiceException("Le privilège est obligatoire");
        UserPrincipal principal = requireAuthenticated();
        if (!hasPrivilege(code)) throw new ServiceException("Accès refusé : privilège " + code + " requis");
        return principal;
    }
    @Override public boolean hasPrivilege(String code) {
        UserPrincipal principal=SessionManager.getSession();
        if(principal==null||code==null||code.isBlank())return false;
        var user=users.findById(principal.id());
        if(user==null||!Boolean.TRUE.equals(user.getActif())){SessionManager.clear();return false;}
        return roles.findRolesByUtilisateurId(principal.id()).stream()
                .anyMatch(role->roles.getPrivileges(role.getId()).contains(code));
    }
}
