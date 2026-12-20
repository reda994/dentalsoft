package ma.dentalsoft.ui.modules.medicaments.view;

import ma.dentalsoft.domain.medicaments.Medicament;
import ma.dentalsoft.ui.modules.medicaments.controller.api.MedicamentController;
import ma.dentalsoft.ui.view.palette.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.List;

public class MedicamentView extends JPanel {
    private final MedicamentController controller;
    private final JTextField nomField = new JTextField(24);
    private final JTextField formeField = new JTextField(24);
    private final JTextField principeActifField = new JTextField(24);
    private final JTextField searchField = new JTextField(24);
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Nom", "Forme", "Principe actif", "État"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final JButton saveButton = Theme.primaryButton("Ajouter");
    private final JButton deactivateButton = Theme.secondaryButton("Désactiver");
    private Long selectedId;
    private List<Medicament> loadedMedicaments = List.of();

    public MedicamentView(MedicamentController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(16, 16));
        setBorder(new EmptyBorder(20, 20, 20, 20));
        setBackground(Theme.BACKGROUND);
        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setOpaque(false);
        top.add(buildForm(), BorderLayout.NORTH);
        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));
        search.setOpaque(false);
        search.add(new JLabel("Rechercher (nom, forme, principe actif) :"));
        search.add(searchField);
        top.add(search, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildActions(), BorderLayout.SOUTH);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) selectRow();
        });
        saveButton.addActionListener(event -> save());
        deactivateButton.addActionListener(event -> deactivate());
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent event) { filter(); }
            public void removeUpdate(DocumentEvent event) { filter(); }
            public void changedUpdate(DocumentEvent event) { filter(); }
        });
        load();
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Theme.SURFACE);
        form.setBorder(Theme.cardBorder());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        addField(form, c, 0, "Nom :", nomField);
        addField(form, c, 1, "Forme :", formeField);
        addField(form, c, 2, "Principe actif :", principeActifField);
        return form;
    }

    private void addField(JPanel panel, GridBagConstraints c, int row, String label, JTextField field) {
        c.gridx = 0; c.gridy = row; c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1; c.weightx = 1;
        panel.add(field, c);
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        JButton clearButton = Theme.secondaryButton("Nouveau");
        clearButton.addActionListener(event -> clearForm());
        actions.add(clearButton);
        actions.add(deactivateButton);
        actions.add(saveButton);
        return actions;
    }

    private void load() {
        setBusy(true);
        new SwingWorker<List<Medicament>, Void>() {
            @Override protected List<Medicament> doInBackground() { return controller.findAll(); }
            @Override protected void done() {
                setBusy(false);
                try { display(get()); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void display(List<Medicament> medicaments) {
        loadedMedicaments = List.copyOf(medicaments);
        filter();
    }

    private void filter() {
        tableModel.setRowCount(0);
        String query = searchField.getText().trim().toLowerCase(java.util.Locale.ROOT);
        for (Medicament medicament : loadedMedicaments) {
            String searchable = (medicament.nom() + " " + medicament.forme() + " " + medicament.principeActif())
                    .toLowerCase(java.util.Locale.ROOT);
            if (!searchable.contains(query)) continue;
            tableModel.addRow(new Object[]{medicament.id(), medicament.nom(), medicament.forme(),
                    medicament.principeActif(), medicament.actif() ? "Actif" : "Désactivé"});
        }
    }

    private void selectRow() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        selectedId = ((Number) tableModel.getValueAt(row, 0)).longValue();
        nomField.setText((String) tableModel.getValueAt(row, 1));
        formeField.setText((String) tableModel.getValueAt(row, 2));
        principeActifField.setText((String) tableModel.getValueAt(row, 3));
        boolean active = "Actif".equals(tableModel.getValueAt(row, 4));
        saveButton.setText(active ? "Enregistrer" : "Désactivé");
        saveButton.setEnabled(active);
        deactivateButton.setEnabled(active);
    }

    private void save() {
        setBusy(true);
        new SwingWorker<Medicament, Void>() {
            @Override protected Medicament doInBackground() {
                if (selectedId == null) {
                    return controller.create(nomField.getText(), formeField.getText(), principeActifField.getText());
                }
                controller.update(selectedId, nomField.getText(), formeField.getText(), principeActifField.getText());
                return null;
            }
            @Override protected void done() {
                setBusy(false);
                try { get(); clearForm(); load(); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void deactivate() {
        if (selectedId == null) return;
        int answer = JOptionPane.showConfirmDialog(this,
                "Désactiver ce médicament ? Il restera visible dans l'historique.",
                "Confirmation", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) return;
        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() { controller.deactivate(selectedId); return null; }
            @Override protected void done() {
                setBusy(false);
                try { get(); clearForm(); load(); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void clearForm() {
        selectedId = null;
        table.clearSelection();
        nomField.setText("");
        formeField.setText("");
        principeActifField.setText("");
        saveButton.setText("Ajouter");
        saveButton.setEnabled(true);
        deactivateButton.setEnabled(false);
    }

    private void setBusy(boolean busy) {
        saveButton.setEnabled(!busy && (selectedId == null || saveButton.getText().equals("Enregistrer")));
        deactivateButton.setEnabled(!busy && selectedId != null);
    }

    private void showError(Exception exception) {
        Throwable cause = exception.getCause() == null ? exception : exception.getCause();
        JOptionPane.showMessageDialog(this, cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
