package ma.dentalsoft.ui.modules.authentication.view;

import ma.dentalsoft.dto.security.authentication.PasswordChangeRequest;
import ma.dentalsoft.service.security.authentication.api.AuthService;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.ui.view.palette.alert.Alert;
import ma.dentalsoft.ui.view.palette.fields.PasswordInputPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class PasswordChangeDialog extends JDialog {
    private final AuthService authService;
    private final PasswordInputPanel oldPasswordPanel = new PasswordInputPanel();
    private final PasswordInputPanel newPasswordPanel = new PasswordInputPanel();
    private final PasswordInputPanel confirmPasswordPanel = new PasswordInputPanel();
    private final JButton confirmButton = Theme.primaryButton("Valider la modification");

    public PasswordChangeDialog(Window owner, AuthService authService) {
        super(owner, "Changer mon mot de passe", ModalityType.APPLICATION_MODAL);
        this.authService = authService;
        setSize(560, 480);
        setLocationRelativeTo(owner);
        setResizable(false);
        setContentPane(buildContent());
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());

        JLabel title = new JLabel("Sécurité du compte");
        title.setFont(Theme.titleFont());
        title.setForeground(Theme.PRIMARY);

        JLabel subtitle = new JLabel("<html>Au moins 8 caractères, avec majuscule, minuscule, chiffre et caractère spécial.</html>");
        subtitle.setFont(Theme.subtitleFont());
        subtitle.setForeground(Theme.TEXT_MUTED);

        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(20));

        addField(card, "Mot de passe actuel :", oldPasswordPanel);
        addField(card, "Nouveau mot de passe :", newPasswordPanel);
        addField(card, "Confirmation du mot de passe :", confirmPasswordPanel);

        confirmButton.addActionListener(e -> submit());
        JButton cancelBtn = Theme.secondaryButton("Annuler");
        cancelBtn.addActionListener(e -> dispose());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(cancelBtn);
        actions.add(confirmButton);

        card.add(Box.createVerticalGlue());
        card.add(actions);

        root.add(card, BorderLayout.CENTER);
        return root;
    }

    private void addField(JPanel card, String label, JComponent comp) {
        JLabel l = new JLabel(label);
        l.setFont(Theme.font(Font.BOLD, 12));
        l.setForeground(Theme.TEXT);
        card.add(l);
        card.add(Box.createVerticalStrut(4));
        card.add(comp);
        card.add(Box.createVerticalStrut(12));
    }

    private void submit() {
        String oldP = new String(oldPasswordPanel.getPassword());
        String newP = new String(newPasswordPanel.getPassword());
        String confP = new String(confirmPasswordPanel.getPassword());

        if (oldP.isBlank() || newP.isBlank() || confP.isBlank()) {
            Alert.error(this, "Veuillez renseigner tous les champs.");
            return;
        }

        confirmButton.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                authService.changePassword(new PasswordChangeRequest(oldP, newP, confP));
                return null;
            }
            @Override protected void done() {
                confirmButton.setEnabled(true);
                try {
                    get();
                    Alert.success(PasswordChangeDialog.this, "Votre mot de passe a été modifié avec succès.");
                    dispose();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    Alert.error(PasswordChangeDialog.this, cause.getMessage());
                }
            }
        }.execute();
    }
}
