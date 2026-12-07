package ma.dentalsoft.ui.view.palette.fields;

import ma.dentalsoft.ui.view.palette.Theme;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class PasswordInputPanel extends JPanel {
    private final JPasswordField passwordField;
    private final JButton toggleButton;
    private boolean passwordVisible = false;

    public PasswordInputPanel() {
        setLayout(new BorderLayout());
        setOpaque(false);
        setPreferredSize(new Dimension(340, 42));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        passwordField = new JPasswordField();
        passwordField.setFont(Theme.font(Font.PLAIN, 14));
        passwordField.setBackground(Theme.FIELD_BG);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1),
                new EmptyBorder(4, 10, 4, 10)
        ));

        toggleButton = new JButton("👁");
        toggleButton.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 15));
        toggleButton.setPreferredSize(new Dimension(42, 42));
        toggleButton.setOpaque(true);
        toggleButton.setBackground(Theme.FIELD_BG);
        toggleButton.setForeground(Theme.TEXT_MUTED);
        toggleButton.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1));
        toggleButton.setFocusPainted(false);
        toggleButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        toggleButton.addActionListener(e -> togglePasswordVisibility());

        add(passwordField, BorderLayout.CENTER);
        add(toggleButton, BorderLayout.EAST);
    }

    private void togglePasswordVisibility() {
        passwordVisible = !passwordVisible;
        if (passwordVisible) {
            passwordField.setEchoChar((char) 0);
            toggleButton.setText("🔒");
        } else {
            passwordField.setEchoChar('•');
            toggleButton.setText("👁");
        }
    }

    public char[] getPassword() { return passwordField.getPassword(); }
    public void setText(String text) { passwordField.setText(text); }
    public JPasswordField getPasswordField() { return passwordField; }
}
