package ma.dentalsoft.ui.modules.authentication.controller.impl;

import ma.dentalsoft.dto.security.authentication.AuthRequest;
import ma.dentalsoft.dto.security.authentication.AuthResult;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;
import ma.dentalsoft.service.security.authentication.api.AuthService;
import ma.dentalsoft.shared.consoleLog.ConsoleLogger;
import ma.dentalsoft.ui.modules.authentication.controller.api.LoginController;
import ma.dentalsoft.ui.modules.authentication.view.LoginUI;
import ma.dentalsoft.ui.modules.dashboard.view.MainWorkspaceFrame;
import ma.dentalsoft.ui.view.palette.alert.Alert;

public class LoginControllerImpl implements LoginController {

    private final AuthService service;
    private LoginUI view;

    public LoginControllerImpl(AuthService service) {
        this.service = service;
    }

    @Override
    public void showLoginView() {
        ConsoleLogger.info("Affichage de l'écran d'authentification...");
        if (view == null || !view.isDisplayable()) {
            view = new LoginUI(this);
        }
        view.clearErrors();
        view.setVisible(true);
    }

    @Override
    public void prepareForLogout() {
        if (view != null) view.prepareForLogout();
    }

    @Override
    public void onLoginRequested(String login, String password) {
        String lg = (login == null) ? "" : login.trim();
        String pw = (password == null) ? "" : password;

        AuthResult result = service.authenticate(new AuthRequest(lg, pw));

        // 1. Erreurs de formulaire
        if (result.getFieldErrors() != null && !result.getFieldErrors().isEmpty()) {
            view.showFieldErrors(result.getFieldErrors());
            return;
        }

        // 2. Échec métier
        if (!result.isSuccess() || result.getPrincipal() == null) {
            view.showGlobalError(result.getMessage());
            return;
        }

        // 3. Succès
        UserPrincipal principal = result.getPrincipal();
        view.rememberSuccessfulLogin(principal.login());
        Alert.success(view, "Bienvenue " + principal.getNomComplet());
        view.setVisible(false);
        onLoginSuccess(principal);
    }

    @Override
    public void onCancelRequested() {
        if (Alert.confirm(view, "Voulez-vous quitter DentalSoft ?")) {
            if (view != null) view.dispose();
            System.exit(0);
        }
    }

    @Override
    public void onLoginSuccess(UserPrincipal principal) {
        ConsoleLogger.info("Connexion réussie : " + principal.getNomComplet());
        PatientController patients = ApplicationContext.getInstance().getBean(PatientController.class);
        new MainWorkspaceFrame(principal, service, this, patients).setVisible(true);
    }
}
