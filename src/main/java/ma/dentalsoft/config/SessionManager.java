package ma.dentalsoft.config;

import ma.dentalsoft.dto.security.authentication.UserPrincipal;

public final class SessionManager {
    private static UserPrincipal currentSession;
    private SessionManager() {}

    public static synchronized void setSession(UserPrincipal principal) { currentSession = principal; }
    public static synchronized UserPrincipal getSession() { return currentSession; }
    public static synchronized void clear() { currentSession = null; }
    public static synchronized boolean isAuthenticated() { return currentSession != null; }
    public static synchronized boolean hasPrivilege(String code) {
        return currentSession != null && currentSession.privileges() != null && currentSession.privileges().contains(code);
    }
}
