package ma.dentalsoft.ui.modules.dashboard.view;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.service.billing.api.GestionFacturation;
import ma.dentalsoft.ui.modules.billing.view.FacturationDialog;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.service.security.authentication.api.AuthService;
import ma.dentalsoft.ui.modules.authentication.controller.api.LoginController;
import ma.dentalsoft.ui.modules.authentication.view.UserProfileDialog;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.ui.view.palette.alert.Alert;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class MainWorkspaceFrame extends JFrame {
    private final AuthService authService;
    private final LoginController loginController;
    private UserPrincipal principal;
    private JButton userProfileBtn;

    public MainWorkspaceFrame(UserPrincipal principal, AuthService authService, LoginController loginController) {
        this.principal = principal;
        this.authService = authService;
        this.loginController = loginController;

        setTitle("DentalSoft V1.0 — Espace de Travail Cabinet Dentaire");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 750);
        setLocationRelativeTo(null);
        setContentPane(buildRoot());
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

        userProfileBtn = Theme.secondaryButton("👤 " + principal.getNomComplet() + " (" + principal.role() + ")");
        userProfileBtn.addActionListener(e -> {
            UserProfileDialog dialog = new UserProfileDialog(this, authService, updatedPrincipal -> {
                this.principal = updatedPrincipal;
                userProfileBtn.setText("👤 " + principal.getNomComplet() + " (" + principal.role() + ")");
            });
            dialog.setVisible(true);
        });

        JButton logoutBtn = Theme.primaryButton("Déconnexion");
        logoutBtn.setBackground(Theme.ERROR);
        logoutBtn.addActionListener(e -> {
            if (Alert.confirm(this, "Voulez-vous vraiment fermer votre session ?")) {
                authService.logout();
                dispose();
                loginController.prepareForLogout();
                loginController.showLoginView();
            }
        });

        if (principal.role() != RoleType.ADMIN && principal.privileges() != null && principal.privileges().contains("BILLING_READ")) {
            JButton facturation = Theme.secondaryButton("Facturation");
            facturation.addActionListener(e -> {
                var service = ApplicationContext.getInstance().getBean(GestionFacturation.class);
                new FacturationDialog(this, service, principal.privileges().contains("BILLING_WRITE")).setVisible(true);
            });
            rightPanel.add(facturation);
        }
        rightPanel.add(userProfileBtn);
        rightPanel.add(logoutBtn);
        header.add(rightPanel, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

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
        root.add(body, BorderLayout.CENTER);

        return root;
    }
}
