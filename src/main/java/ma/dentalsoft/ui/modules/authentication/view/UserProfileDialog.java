package ma.dentalsoft.ui.modules.authentication.view;

import ma.dentalsoft.domain.enums.Sexe;
import ma.dentalsoft.dto.security.authentication.*;
import ma.dentalsoft.service.security.authentication.api.AuthService;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.ui.view.palette.alert.Alert;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.util.StringJoiner;
import java.util.function.Consumer;

public final class UserProfileDialog extends JDialog {
    private final AuthService authService;
    private final Consumer<UserPrincipal> onProfileUpdated;
    private UserProfileDto profile;

    private final JTextField nomField = new JTextField();
    private final JTextField prenomField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField telField = new JTextField();
    private final JTextField cinField = new JTextField();
    private final JTextField adresseField = new JTextField();
    private final JTextField dateNaissanceField = new JTextField();
    private final JTextField avatarField = new JTextField();
    private final JComboBox<Sexe> sexeCombo = new JComboBox<>(Sexe.values());
    private final JButton saveButton = Theme.primaryButton("Enregistrer les modifications");

    public UserProfileDialog(Window owner, AuthService authService, Consumer<UserPrincipal> onProfileUpdated) {
        super(owner, "DentalSoft — Mon profil & Périmètre d'accès", ModalityType.APPLICATION_MODAL);
        this.authService = authService;
        this.onProfileUpdated = onProfileUpdated;
        this.profile = authService.getCurrentProfile();

        setSize(1020, 680);
        setLocationRelativeTo(owner);
        setResizable(false);
        setContentPane(buildContent());
        fillFields();
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(new EmptyBorder(18, 18, 18, 18));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Mon profil et ma session");
        title.setFont(Theme.titleFont());
        title.setForeground(Theme.PRIMARY);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton pwdBtn = Theme.secondaryButton("Changer le mot de passe");
        pwdBtn.addActionListener(e -> new PasswordChangeDialog(this, authService).setVisible(true));
        JButton closeBtn = Theme.secondaryButton("Fermer");
        closeBtn.addActionListener(e -> dispose());
        actions.add(pwdBtn);
        actions.add(closeBtn);
        header.add(title, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Body
        JPanel centerPanel = new JPanel(new BorderLayout(16, 0));
        centerPanel.setOpaque(false);
        centerPanel.add(buildSessionCard(), BorderLayout.WEST);

        JPanel detailsGrid = new JPanel(new GridLayout(1, 2, 16, 0));
        detailsGrid.setOpaque(false);
        detailsGrid.add(buildPersonalCard());
        detailsGrid.add(buildProfessionalCard());
        centerPanel.add(detailsGrid, BorderLayout.CENTER);

        root.add(centerPanel, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildSessionCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setPreferredSize(new Dimension(310, 0));
        card.setBorder(Theme.cardBorder());

        JLabel avatar = new JLabel(profile.roles() != null && profile.roles().contains(ma.dentalsoft.domain.enums.RoleType.MEDECIN) ? "👨‍⚕️" : "👤", JLabel.CENTER);
        avatar.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 60));
        avatar.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel name = new JLabel(profile.getNomComplet(), JLabel.CENTER);
        name.setFont(Theme.font(Font.BOLD, 18));
        name.setForeground(Theme.PRIMARY);
        name.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel role = new JLabel(roleNames(), JLabel.CENTER);
        role.setFont(Theme.font(Font.BOLD, 12));
        role.setForeground(Theme.ACCENT);
        role.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(avatar);
        card.add(Box.createVerticalStrut(4));
        card.add(name);
        card.add(Box.createVerticalStrut(2));
        card.add(role);
        card.add(Box.createVerticalStrut(18));
        card.add(createSessionRow("Identifiant", "#" + profile.id()));
        card.add(createSessionRow("Login", "@" + profile.login()));
        card.add(createSessionRow("Sexe", profile.sexe() != null ? profile.sexe().name() : "Non renseigné"));
        card.add(createSessionRow("Session ouverte", Theme.formatDateTime(profile.debutSession())));
        card.add(createSessionRow("Connexion précédente", Theme.formatDateTime(profile.derniereConnexion())));

        StringJoiner sj = new StringJoiner(", ");
        if (profile.privileges() != null) profile.privileges().forEach(sj::add);
        card.add(createSessionRow("Rôles", roleNames()));
        card.add(createSessionRow("Privilèges", sj.length() == 0 ? "Standard" : sj.toString()));

        card.add(Box.createVerticalGlue());
        return card;
    }

    private JPanel buildPersonalCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());

        JLabel heading = new JLabel("Informations personnelles");
        heading.setFont(Theme.font(Font.BOLD, 16));
        heading.setForeground(Theme.TEXT);
        card.add(heading);
        card.add(Box.createVerticalStrut(14));

        addFormField(card, "Nom * :", nomField);
        addFormField(card, "Prénom :", prenomField);
        addFormField(card, "Email * :", emailField);
        addFormField(card, "Téléphone :", telField);
        addFormField(card, "CIN :", cinField);
        addFormField(card, "Date de naissance (AAAA-MM-JJ) :", dateNaissanceField);
        addFormField(card, "Adresse de résidence :", adresseField);
        addFormField(card, "Avatar (chemin ou URL) :", avatarField);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton resetBtn = Theme.secondaryButton("Réinitialiser");
        resetBtn.addActionListener(e -> fillFields());
        saveButton.addActionListener(e -> saveProfile());
        actions.add(resetBtn);
        actions.add(saveButton);

        card.add(Box.createVerticalGlue());
        card.add(actions);
        return card;
    }

    private JPanel buildProfessionalCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());

        JLabel heading = new JLabel("Informations professionnelles");
        heading.setFont(Theme.font(Font.BOLD, 16));
        heading.setForeground(Theme.TEXT);
        card.add(heading);
        card.add(Box.createVerticalStrut(14));

        card.add(createProRow("Rôles applicatifs", roleNames()));
        card.add(createProRow("Date de naissance", Theme.formatDate(profile.dateNaissance())));

        if (profile.informationsProfessionnelles() != null) {
            profile.informationsProfessionnelles().forEach((k, v) -> card.add(createProRow(k, v)));
        }

        card.add(Box.createVerticalGlue());
        return card;
    }

    private void addFormField(JPanel card, String label, JComponent comp) {
        JLabel l = new JLabel(label);
        l.setFont(Theme.font(Font.BOLD, 12));
        l.setForeground(Theme.TEXT_MUTED);
        comp.setFont(Theme.font(Font.PLAIN, 13));
        comp.setPreferredSize(new Dimension(320, 34));
        comp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        if (comp instanceof JTextField tf) {
            tf.setBackground(Theme.FIELD_BG);
            tf.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER, 1),
                    new EmptyBorder(4, 8, 4, 8)
            ));
        }
        card.add(l);
        card.add(Box.createVerticalStrut(2));
        card.add(comp);
        card.add(Box.createVerticalStrut(8));
    }

    private JPanel createSessionRow(String label, String value) {
        JPanel line = new JPanel(new BorderLayout(6, 2));
        line.setOpaque(false);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        JLabel k = new JLabel(label);
        k.setFont(Theme.font(Font.BOLD, 11));
        k.setForeground(Theme.TEXT_MUTED);
        JLabel v = new JLabel("<html>" + (value != null ? value : "Non renseigné") + "</html>");
        v.setFont(Theme.font(Font.PLAIN, 12));
        v.setForeground(Theme.TEXT);
        line.add(k, BorderLayout.NORTH);
        line.add(v, BorderLayout.CENTER);
        return line;
    }

    private JPanel createProRow(String label, String value) {
        JPanel line = new JPanel(new BorderLayout(8, 0));
        line.setOpaque(false);
        line.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        JLabel k = new JLabel(label);
        k.setFont(Theme.font(Font.BOLD, 12));
        k.setForeground(Theme.TEXT_MUTED);
        JLabel v = new JLabel(value != null && !value.isBlank() ? value : "Non renseigné", JLabel.RIGHT);
        v.setFont(Theme.font(Font.PLAIN, 12));
        v.setForeground(Theme.TEXT);
        line.add(k, BorderLayout.WEST);
        line.add(v, BorderLayout.CENTER);
        return line;
    }

    private String roleNames() {
        return profile.roles() == null || profile.roles().isEmpty()
                ? (profile.role() == null ? "AUCUN RÔLE" : profile.role().name())
                : String.join(", ", profile.roles().stream().map(Enum::name).toList());
    }

    private void fillFields() {
        nomField.setText(profile.nom() != null ? profile.nom() : "");
        prenomField.setText(profile.prenom() != null ? profile.prenom() : "");
        emailField.setText(profile.email() != null ? profile.email() : "");
        telField.setText(profile.telephone() != null ? profile.telephone() : "");
        cinField.setText(profile.cin() != null ? profile.cin() : "");
        adresseField.setText(profile.adresse() != null ? profile.adresse() : "");
        dateNaissanceField.setText(profile.dateNaissance() != null ? profile.dateNaissance().toString() : "");
        avatarField.setText(profile.avatar() != null ? profile.avatar() : "");
        if (profile.sexe() != null) sexeCombo.setSelectedItem(profile.sexe());
    }

    private void saveProfile() {
        LocalDate birthDate = null;
        String bStr = dateNaissanceField.getText().trim();
        if (!bStr.isBlank()) {
            try { birthDate = LocalDate.parse(bStr); } catch (Exception ex) {
                Alert.error(this, "Format de date invalide. Utilisez AAAA-MM-JJ (ex: 1990-05-24)");
                return;
            }
        }
        UserProfileUpdateRequest req = new UserProfileUpdateRequest(
                nomField.getText().trim(),
                prenomField.getText().trim(),
                emailField.getText().trim(),
                adresseField.getText().trim(),
                cinField.getText().trim(),
                telField.getText().trim(),
                (Sexe) sexeCombo.getSelectedItem(),
                birthDate,
                avatarField.getText().trim()
        );
        saveButton.setEnabled(false);
        new SwingWorker<UserProfileDto, Void>() {
            @Override protected UserProfileDto doInBackground() { return authService.updateCurrentProfile(req); }
            @Override protected void done() {
                saveButton.setEnabled(true);
                try {
                    profile = get();
                    Alert.success(UserProfileDialog.this, "Votre profil a été mis à jour avec succès.");
                    if (onProfileUpdated != null) onProfileUpdated.accept(authService.getCurrentPrincipal());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    Alert.error(UserProfileDialog.this, cause.getMessage());
                }
            }
        }.execute();
    }
}
