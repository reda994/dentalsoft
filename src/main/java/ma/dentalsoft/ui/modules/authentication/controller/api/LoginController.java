package ma.dentalsoft.ui.modules.authentication.controller.api;


import ma.dentalsoft.dto.security.authentication.UserPrincipal;

public interface LoginController {

    void showLoginView();
    void prepareForLogout();

    // callbacks venant de la vue
    void onLoginRequested(String login, String password);
    void onCancelRequested();

    void onLoginSuccess(UserPrincipal principal);
}
