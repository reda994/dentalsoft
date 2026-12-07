package ma.dentalsoft.ui.modules.authentication.view;

import ma.dentalsoft.ui.modules.authentication.controller.api.LoginController;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.ui.view.palette.fields.PasswordInputPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Map;
import java.util.prefs.Preferences;

public class LoginUI extends JFrame {
    private static final String PREF_LOGIN = "saved_login";
    private static final String PREF_PASSWORD = "saved_password";
    private static final String PREF_REMEMBER = "remember_me";
    private static final Preferences PREFS = Preferences.userNodeForPackage(LoginUI.class);

    private final LoginController controller;
    private JTextField loginField;
    private PasswordInputPanel passwordPanel;
    private JCheckBox rememberMeCheckBox;
    private JLabel errorLabel;
    private JButton loginButton;

    public LoginUI(LoginController controller) {
        this.controller = controller;
        setTitle("DentalSoft — Authentification Cabinet Dentaire");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(960, 580);
        setMinimumSize(new Dimension(880, 520));
        setLocationRelativeTo(null);
        setResizable(false);
        setContentPane(buildRoot());
        loadSavedCredentials();
        getRootPane().setDefaultButton(loginButton);
    }

    private JPanel buildRoot() {
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setBackground(Theme.BACKGROUND);
        root.add(buildHeroPanel());
        root.add(buildFormPanel());
        return root;
    }

    private JPanel buildHeroPanel() {
        JPanel hero = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, Theme.PRIMARY, getWidth(), getHeight(), new Color(6, 26, 52));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 12));
                g2.fillOval(-80, -80, 360, 360);
                g2.fillOval(getWidth() - 180, getHeight() - 180, 280, 280);
                g2.dispose();
            }
        };
        hero.setLayout(new GridBagLayout());

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);

        JLabel icon = new JLabel("✨", JLabel.CENTER);
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 64));
        icon.setForeground(Theme.ACCENT);
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel brand = new JLabel("DENTALSOFT", JLabel.CENTER);
        brand.setFont(Theme.font(Font.BOLD, 28));
        brand.setForeground(Color.WHITE);
        brand.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel cabinet = new JLabel("Cabinet Médical YOU SMILE", JLabel.CENTER);
        cabinet.setFont(Theme.font(Font.PLAIN, 15));
        cabinet.setForeground(Theme.ACCENT_SOFT);
        cabinet.setAlignmentX(Component.CENTER_ALIGNMENT);

        box.add(icon);
        box.add(Box.createVerticalStrut(10));
        box.add(brand);
        box.add(Box.createVerticalStrut(6));
        box.add(cabinet);
        hero.add(box);
        return hero;
    }

    private JPanel buildFormPanel() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(Theme.BACKGROUND);
        outer.setBorder(new EmptyBorder(30, 35, 30, 35));

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());

        JLabel badge = new JLabel("ESPACE SÉCURISÉ");
        badge.setFont(Theme.font(Font.BOLD, 12));
        badge.setForeground(Theme.ACCENT);

        JLabel title = new JLabel("Bienvenue");
        title.setFont(Theme.titleFont());
        title.setForeground(Theme.TEXT);

        loginField = new JTextField();
        loginField.setFont(Theme.font(Font.PLAIN, 14));
        loginField.setPreferredSize(new Dimension(340, 42));
        loginField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        loginField.setBackground(Theme.FIELD_BG);
        loginField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1),
                new EmptyBorder(4, 10, 4, 10)
        ));

        passwordPanel = new PasswordInputPanel();

        rememberMeCheckBox = new JCheckBox("Se souvenir de moi");
        rememberMeCheckBox.setFont(Theme.font(Font.PLAIN, 13));
        rememberMeCheckBox.setForeground(Theme.TEXT_MUTED);
        rememberMeCheckBox.setOpaque(false);
        rememberMeCheckBox.setFocusPainted(false);
        rememberMeCheckBox.setCursor(new Cursor(Cursor.HAND_CURSOR));

        errorLabel = new JLabel(" ");
        errorLabel.setFont(Theme.errorFont());
        errorLabel.setForeground(Theme.ERROR);

        loginButton = Theme.primaryButton("Se connecter");
        loginButton.setPreferredSize(new Dimension(170, 42));
        loginButton.addActionListener(e -> {
            errorLabel.setText(" ");
            controller.onLoginRequested(
                    loginField.getText(),
                    new String(passwordPanel.getPassword())
            );
        });

        JButton cancelButton = Theme.secondaryButton("Quitter");
        cancelButton.setPreferredSize(new Dimension(120, 42));
        cancelButton.addActionListener(e -> controller.onCancelRequested());

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttonsPanel.setOpaque(false);
        buttonsPanel.add(loginButton);
        buttonsPanel.add(cancelButton);

        card.add(badge);
        card.add(Box.createVerticalStrut(4));
        card.add(title);
        card.add(Box.createVerticalStrut(20));
        card.add(new JLabel("Nom d'utilisateur / Login :"));
        card.add(Box.createVerticalStrut(4));
        card.add(loginField);
        card.add(Box.createVerticalStrut(14));
        card.add(new JLabel("Mot de passe :"));
        card.add(Box.createVerticalStrut(4));
        card.add(passwordPanel);
        card.add(Box.createVerticalStrut(10));
        card.add(rememberMeCheckBox);
        card.add(Box.createVerticalStrut(10));
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(15));
        card.add(buttonsPanel);
        card.add(Box.createVerticalGlue());

        outer.add(card, BorderLayout.CENTER);
        return outer;
    }

    private void loadSavedCredentials() {
        String savedLogin = PREFS.get(PREF_LOGIN, "");
        boolean rememberMe = PREFS.getBoolean(PREF_REMEMBER, false);
        if (!savedLogin.isBlank()) loginField.setText(savedLogin);
        rememberMeCheckBox.setSelected(rememberMe);
        if (rememberMe) {
            String savedPw = PREFS.get(PREF_PASSWORD, "");
            if (!savedPw.isBlank()) passwordPanel.setText(savedPw);
        }
    }

    public void showError(String msg) {
        errorLabel.setText(msg != null && !msg.isBlank() ? msg : "Erreur d'authentification");
    }

    public void showFieldErrors(Map<String, String> errors) {
        if (errors.containsKey("login")) errorLabel.setText(errors.get("login"));
        else if (errors.containsKey("password")) errorLabel.setText(errors.get("password"));
        else errorLabel.setText(errors.getOrDefault("_global", "Champs invalides"));
    }

    public void clearErrors() {
        if (errorLabel != null) errorLabel.setText(" ");
    }

    public void prepareForLogout() {
        if (!rememberMeCheckBox.isSelected()) {
            passwordPanel.setText("");
        }
    }

    public void showGlobalError(String message) {
        showError(message);
    }

    public void rememberSuccessfulLogin(String login) {
        if (login == null || login.isBlank()) return;
        if (rememberMeCheckBox.isSelected()) {
            PREFS.put(PREF_LOGIN, login.trim());
            PREFS.putBoolean(PREF_REMEMBER, true);
        } else {
            PREFS.remove(PREF_LOGIN);
            PREFS.putBoolean(PREF_REMEMBER, false);
        }
    }

}
