package ma.dentalsoft.ui.view.palette;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Theme {
    public static final Color PRIMARY       = new Color(11, 47, 89);
    public static final Color PRIMARY_HOVER = new Color(17, 69, 119);
    public static final Color ACCENT        = new Color(0, 172, 169);
    public static final Color ACCENT_SOFT   = new Color(221, 247, 246);
    public static final Color BACKGROUND    = new Color(241, 247, 250);
    public static final Color SURFACE       = Color.WHITE;
    public static final Color TEXT          = new Color(24, 44, 62);
    public static final Color TEXT_MUTED    = new Color(102, 119, 132);
    public static final Color FIELD_BG      = new Color(247, 250, 252);
    public static final Color BORDER        = new Color(200, 218, 228);
    public static final Color ERROR         = new Color(207, 75, 82);
    public static final Color SUCCESS       = new Color(32, 145, 102);

    private static final DateTimeFormatter D_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static Font font(int style, float size) {
        return new Font("Segoe UI", style, Math.round(size));
    }
    public static Font titleFont() { return font(Font.BOLD, 22); }
    public static Font subtitleFont() { return font(Font.PLAIN, 13); }
    public static Font errorFont() { return font(Font.BOLD, 12); }

    public static String formatDate(LocalDate d) {
        return d == null ? "Non renseigné" : D_FMT.format(d);
    }
    public static String formatDateTime(LocalDateTime dt) {
        return dt == null ? "Première connexion" : DT_FMT.format(dt);
    }

    public static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(font(Font.BOLD, 13));
        b.setBackground(PRIMARY);
        b.setForeground(SURFACE);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(10, 20, 10, 20));
        return b;
    }

    public static JButton secondaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(font(Font.BOLD, 13));
        b.setBackground(ACCENT_SOFT);
        b.setForeground(PRIMARY);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorderPainted(true);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(9, 18, 9, 18)
        ));
        return b;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(22, 22, 22, 22)
        );
    }
}
