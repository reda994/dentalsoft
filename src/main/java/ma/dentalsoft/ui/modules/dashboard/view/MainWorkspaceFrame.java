package ma.dentalsoft.ui.modules.dashboard.view;

import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.service.security.authentication.api.AuthService;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;
import ma.dentalsoft.ui.modules.patient.view.PatientManagementPanel;
import ma.dentalsoft.ui.modules.authentication.controller.api.LoginController;
import ma.dentalsoft.ui.modules.authentication.view.UserProfileDialog;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.ui.view.palette.alert.Alert;
import ma.dentalsoft.ui.modules.administration.view.AdministrationDialogs;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class MainWorkspaceFrame extends JFrame {
    private final AuthService authService;
    private final LoginController loginController;
    private UserPrincipal principal;
    private JButton userProfileBtn;
    private final PatientController patientController;
    private final Runnable logoutListener = this::onSessionInvalidated;

    public MainWorkspaceFrame(UserPrincipal principal, AuthService authService, LoginController loginController, PatientController patientController) {
        this.principal = principal;
        this.authService = authService;
        this.loginController = loginController;
        this.patientController = patientController;

        setTitle("DentalSoft V1.0 — Espace de Travail Cabinet Dentaire");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 750);
        setLocationRelativeTo(null);
        setContentPane(buildRoot());
        SessionManager.addLogoutListener(logoutListener);
    }

    private JPanel buildRoot() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.PRIMARY);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));

        JLabel brand = new JLabel("✨ DENTALSOFT — YOU SMILE");
        brand.setFont(Theme.font(Font.BOLD, 17));
        brand.setForeground(Color.WHITE);
        header.add(brand, BorderLayout.WEST);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightPanel.setOpaque(false);

        addActionIf("USER_MANAGE", "Comptes", () -> AdministrationDialogs.users(this), rightPanel);
        addActionIf("CABINET_MANAGE", "Cabinet", () -> AdministrationDialogs.cabinet(this), rightPanel);
        addActionIf("EXPENSE_MANAGE", "Charges", () -> AdministrationDialogs.charges(this), rightPanel);
        addActionIf("BILLING_READ", "Finances", () -> AdministrationDialogs.report(this), rightPanel);

        userProfileBtn = Theme.secondaryButton("👤 " + principal.getNomComplet() + " (" + roleNames() + ")");
        userProfileBtn.addActionListener(e -> {
            UserProfileDialog dialog = new UserProfileDialog(this, authService, updatedPrincipal -> {
                this.principal = updatedPrincipal;
                userProfileBtn.setText("👤 " + principal.getNomComplet() + " (" + roleNames() + ")");
            });
            dialog.setVisible(true);
        });

        JButton logoutBtn = Theme.primaryButton("Déconnexion");
        logoutBtn.setBackground(Theme.ERROR);
        logoutBtn.addActionListener(e -> {
            if (Alert.confirm(this, "Voulez-vous vraiment fermer votre session ?")) {
                authService.logout();
            }
        });

        rightPanel.add(userProfileBtn);
        rightPanel.add(logoutBtn);
        header.add(rightPanel, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        CardLayout pageLayout = new CardLayout();
        JPanel pages = new JPanel(pageLayout);
        JButton patientsButton = Theme.secondaryButton("Gestion des patients");
        patientsButton.setVisible(SessionManager.hasPrivilege("PATIENT_READ"));
        patientsButton.addActionListener(e -> {
            if (patientsButton.getText().equals("Gestion des patients")) {
                pages.add(new PatientManagementPanel(patientController), "patients");
                pageLayout.show(pages, "patients");
                patientsButton.setText("Accueil");
            } else {
                pageLayout.show(pages, "home");
                pages.remove(1);
                patientsButton.setText("Gestion des patients");
            }
        });
        header.add(patientsButton, BorderLayout.CENTER);

        // Body
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);

        JPanel welcomeCard = new JPanel();
        welcomeCard.setLayout(new BoxLayout(welcomeCard, BoxLayout.Y_AXIS));
        welcomeCard.setBackground(Theme.SURFACE);
        welcomeCard.setBorder(Theme.cardBorder());

        JLabel wTitle = new JLabel("Bienvenue dans votre espace praticien, " + principal.getNomComplet());
        wTitle.setFont(Theme.titleFont());
        wTitle.setForeground(Theme.PRIMARY);
        wTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel wSub = new JLabel("Sélectionnez une option dans l'en-tête pour gérer votre profil ou naviguer.");
        wSub.setFont(Theme.subtitleFont());
        wSub.setForeground(Theme.TEXT_MUTED);
        wSub.setAlignmentX(Component.CENTER_ALIGNMENT);

        welcomeCard.add(wTitle);
        welcomeCard.add(Box.createVerticalStrut(8));
        welcomeCard.add(wSub);

        body.add(welcomeCard);
        pages.add(body, "home");
        root.add(pages, BorderLayout.CENTER);

        return root;
    }

    private void addActionIf(String privilege, String label, Runnable action, JPanel target) {
        if (!SessionManager.hasPrivilege(privilege)) return;
        JButton button = Theme.secondaryButton(label);
        button.addActionListener(e -> action.run());
        target.add(button);
    }

    private String roleNames() {
        return principal.roles() == null || principal.roles().isEmpty()
                ? String.valueOf(principal.role())
                : String.join(", ", principal.roles().stream().map(Enum::name).toList());
    }

    @Override public void dispose() {
        SessionManager.removeLogoutListener(logoutListener);
        for (Window child : getOwnedWindows()) child.dispose();
        super.dispose();
    }

    private void onSessionInvalidated() {
        Runnable closeProtectedUi = () -> {
            dispose();
            loginController.prepareForLogout();
            loginController.showLoginView();
        };
        if (SwingUtilities.isEventDispatchThread()) closeProtectedUi.run();
        else SwingUtilities.invokeLater(closeProtectedUi);
    }
}
