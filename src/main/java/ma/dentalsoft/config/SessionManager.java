package ma.dentalsoft.config;

import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import java.util.concurrent.CopyOnWriteArrayList;

public final class SessionManager {
    private static UserPrincipal currentSession;
    private static final CopyOnWriteArrayList<Runnable> logoutListeners = new CopyOnWriteArrayList<>();
    private SessionManager() {}

    public static synchronized void setSession(UserPrincipal principal) { currentSession = principal; }
    public static synchronized UserPrincipal getSession() { return currentSession; }
    public static synchronized void clear() {
        boolean hadSession = currentSession != null;
        currentSession = null;
        if (hadSession) logoutListeners.forEach(listener -> {
            try { listener.run(); } catch (RuntimeException ignored) { }
        });
    }
    public static void addLogoutListener(Runnable listener) { if (listener != null) logoutListeners.addIfAbsent(listener); }
    public static void removeLogoutListener(Runnable listener) { logoutListeners.remove(listener); }
    public static synchronized boolean isAuthenticated() { return currentSession != null; }
    public static synchronized boolean hasPrivilege(String code) {
        return currentSession != null && currentSession.privileges() != null && currentSession.privileges().contains(code);
    }
}
