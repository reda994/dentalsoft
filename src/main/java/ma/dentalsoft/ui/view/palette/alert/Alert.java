package ma.dentalsoft.ui.view.palette.alert;

import ma.dentalsoft.ui.view.palette.Theme;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public final class Alert {
    private static final Color INFO_BG    = new Color(52, 152, 219);
    private static final Color SUCCESS_BG = new Color(17, 69, 119);
    private static final Color WARNING_BG = new Color(241, 196, 15);
    private static final Color ERROR_BG   = new Color(207, 75, 82);

    private Alert() {}

    public static void info(Component parent, String message) { show(parent, "Information", message, INFO_BG, false); }
    public static void success(Component parent, String message) { show(parent, "Succès", message, SUCCESS_BG, false); }
    public static void warning(Component parent, String message) { show(parent, "Attention", message, WARNING_BG, false); }
    public static void error(Component parent, String message) { show(parent, "Erreur", message, ERROR_BG, false); }
    public static boolean confirm(Component parent, String message) { return show(parent, "Confirmation", message, INFO_BG, true); }

    private static boolean show(Component parent, String title, String message, Color headerColor, boolean confirm) {
        final boolean[] result = {false};
        Window owner = (parent != null) ? SwingUtilities.getWindowAncestor(parent) : null;
        JDialog dialog = new JDialog(owner, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(headerColor);
        header.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(Theme.font(Font.BOLD, 15));
        lblTitle.setForeground(Color.WHITE);

        JButton btClose = new JButton("✕");
        btClose.setFont(new Font("SansSerif", Font.BOLD, 14));
        btClose.setForeground(Color.WHITE);
        btClose.setOpaque(false);
        btClose.setContentAreaFilled(false);
        btClose.setBorderPainted(false);
        btClose.setFocusPainted(false);
        btClose.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btClose.addActionListener(e -> dialog.dispose());

        header.add(lblTitle, BorderLayout.WEST);
        header.add(btClose, BorderLayout.EAST);
        makeDraggable(dialog, header);

        JTextArea area = new JTextArea(message != null ? message : "");
        area.setFont(Theme.font(Font.PLAIN, 13));
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(Theme.TEXT);
        area.setBorder(new EmptyBorder(14, 14, 14, 14));

        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setPreferredSize(new Dimension(460, 130));

        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(Theme.SURFACE);
        body.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 1, Theme.BORDER));
        body.add(sp, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 10));
        footer.setBackground(Theme.SURFACE);
        footer.setBorder(BorderFactory.createMatteBorder(0, 1, 1, 1, Theme.BORDER));

        JButton btnOk = Theme.primaryButton(confirm ? "Oui" : "OK");
        btnOk.setPreferredSize(new Dimension(100, 34));
        btnOk.addActionListener(e -> { result[0] = true; dialog.dispose(); });
        footer.add(btnOk);

        JButton btnNo = null;
        if (confirm) {
            btnNo = Theme.secondaryButton("Non");
            btnNo.setPreferredSize(new Dimension(100, 34));
            btnNo.addActionListener(e -> dialog.dispose());
            footer.add(btnNo);
        }

        installKeyBindings(dialog, btnOk, btnNo);

        dialog.add(header, BorderLayout.NORTH);
        dialog.add(body, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return result[0];
    }

    private static void installKeyBindings(JDialog dialog, JButton btnOk, JButton btnNo) {
        JRootPane root = dialog.getRootPane();
        InputMap im = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = root.getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "ALERT_OK");
        am.put("ALERT_OK", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { btnOk.doClick(); }
        });
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "ALERT_CANCEL");
        am.put("ALERT_CANCEL", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (btnNo != null) btnNo.doClick(); else dialog.dispose();
            }
        });
    }

    private static void makeDraggable(JDialog dialog, JComponent dragArea) {
        final Point[] click = {null};
        dragArea.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { click[0] = e.getPoint(); }
        });
        dragArea.addMouseMotionListener(new MouseAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                if (click[0] == null) return;
                Point p = e.getLocationOnScreen();
                dialog.setLocation(p.x - click[0].x, p.y - click[0].y);
            }
        });
    }
}
