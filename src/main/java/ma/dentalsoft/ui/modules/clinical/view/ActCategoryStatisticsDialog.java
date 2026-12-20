package ma.dentalsoft.ui.modules.clinical.view;

import ma.dentalsoft.dto.clinical.ActeCategoryStatisticDTO;
import ma.dentalsoft.ui.modules.clinical.controller.ClinicalController;
import ma.dentalsoft.ui.view.palette.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Reusable M4 statistics view for the patient record and the main dashboard. */
public final class ActCategoryStatisticsDialog extends JDialog {
    private final ClinicalController controller;
    private final Long dossierId;
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Catégorie", "Nombre interventions", "Quantité totale", "Montant total (MAD)"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JButton refresh = Theme.primaryButton("Actualiser");
    private final JLabel status = new JLabel("Prêt");

    public ActCategoryStatisticsDialog(Window owner, ClinicalController controller, Long dossierId) {
        super(owner, dossierId == null ? "Statistiques des actes — Tableau de bord"
                : "Statistiques des actes — Dossier #" + dossierId, ModalityType.APPLICATION_MODAL);
        if (controller == null) throw new IllegalArgumentException("Le contrôleur clinique est obligatoire");
        if (dossierId != null && dossierId <= 0) throw new IllegalArgumentException("ID dossier invalide");
        this.controller = controller;
        this.dossierId = dossierId;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(720, 430));
        setSize(860, 520);
        setLocationRelativeTo(owner);

        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(new EmptyBorder(16, 18, 14, 18));
        JLabel title = new JLabel(dossierId == null ? "Statistiques par catégorie d’acte"
                : "Dossier médical #" + dossierId + " — statistiques par catégorie d’acte");
        title.setFont(Theme.titleFont());
        title.setForeground(Theme.PRIMARY);
        content.add(title, BorderLayout.NORTH);

        JTable table = new JTable(model);
        table.setFont(Theme.font(Font.PLAIN, 12));
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setShowGrid(false);
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 12));
        table.getTableHeader().setBackground(Theme.ACCENT_SOFT);
        table.getTableHeader().setForeground(Theme.PRIMARY);
        table.getTableHeader().setReorderingAllowed(false);
        content.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        refresh.addActionListener(event -> reload());
        JButton close = Theme.secondaryButton("Fermer");
        close.addActionListener(event -> dispose());
        buttons.add(refresh);
        buttons.add(close);
        footer.add(status, BorderLayout.WEST);
        footer.add(buttons, BorderLayout.EAST);
        content.add(footer, BorderLayout.SOUTH);
        setContentPane(content);
        reload();
    }

    private void reload() {
        refresh.setEnabled(false);
        status.setText("Chargement des statistiques…");
        new SwingWorker<List<ActeCategoryStatisticDTO>, Void>() {
            @Override protected List<ActeCategoryStatisticDTO> doInBackground() {
                return controller.loadActStatistics(dossierId);
            }

            @Override protected void done() {
                refresh.setEnabled(true);
                try {
                    model.setRowCount(0);
                    for (ActeCategoryStatisticDTO statistic : get()) {
                        model.addRow(new Object[]{statistic.categorie(), statistic.nombreInterventions(),
                                statistic.quantiteTotale(), statistic.montantTotal()});
                    }
                    status.setText("Statistiques actualisées");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Chargement interrompu");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    showError(cause.getMessage() == null ? "Chargement impossible" : cause.getMessage());
                }
            }
        }.execute();
    }

    private void showError(String message) {
        status.setText("Erreur de chargement");
        JOptionPane.showMessageDialog(this, message, "Statistiques des actes", JOptionPane.ERROR_MESSAGE);
    }
}
