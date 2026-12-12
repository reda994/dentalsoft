package ma.dentalsoft.ui.view.printing;

import ma.dentalsoft.domain.printing.PrintDocument;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.print.PrinterException;
import java.util.concurrent.ExecutionException;

public class HtmlPrintEngine {
    public void preview(Component owner, PrintDocument document) {
        if (document == null) throw new IllegalArgumentException("Le document à imprimer est obligatoire");
        Window window = owner == null ? null : SwingUtilities.getWindowAncestor(owner);
        JDialog dialog = new JDialog(window, document.title(), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setSize(760, 820);
        dialog.setLocationRelativeTo(owner);

        JEditorPane editorPane = new JEditorPane("text/html", document.html());
        editorPane.setEditable(false);
        editorPane.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        editorPane.setCaretPosition(0);

        JButton printButton = new JButton("Imprimer");
        JButton closeButton = new JButton("Fermer");
        printButton.addActionListener(event -> print(editorPane, printButton, dialog));
        closeButton.addActionListener(event -> dialog.dispose());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setBorder(new EmptyBorder(10, 10, 10, 10));
        actions.add(closeButton);
        actions.add(printButton);

        dialog.add(new JScrollPane(editorPane), BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void print(JEditorPane editorPane, JButton printButton, Component owner) {
        printButton.setEnabled(false);
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() throws PrinterException {
                return editorPane.print();
            }

            @Override protected void done() {
                printButton.setEnabled(true);
                try {
                    if (!get()) JOptionPane.showMessageDialog(owner,
                            "L'impression a été annulée.", "Impression", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    JOptionPane.showMessageDialog(owner,
                            "L'impression a été interrompue.", "Impression", JOptionPane.ERROR_MESSAGE);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    JOptionPane.showMessageDialog(owner,
                            cause.getMessage() == null ? "L'impression a échoué." : cause.getMessage(),
                            "Impression", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
