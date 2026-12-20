package ma.dentalsoft.ui.modules.ordonnances.view;

import ma.dentalsoft.domain.medicaments.Medicament;
import ma.dentalsoft.domain.ordonnances.Ordonnance;
import ma.dentalsoft.domain.ordonnances.OrdonnanceStatut;
import ma.dentalsoft.domain.ordonnances.Prescription;
import ma.dentalsoft.domain.printing.PrintDocument;
import ma.dentalsoft.ui.modules.ordonnances.controller.api.OrdonnanceController;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.ui.view.printing.HtmlPrintEngine;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;
import ma.dentalsoft.ui.view.patient.PatientConsultationPicker;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class OrdonnanceView extends JPanel {
    private record InitialData(List<Ordonnance> ordonnances, List<Medicament> medicaments) {}

    private final OrdonnanceController controller;
    private final HtmlPrintEngine printEngine = new HtmlPrintEngine();
    private final PatientConsultationPicker patientConsultationPicker;
    private final JComboBox<Medicament> medicamentCombo = new JComboBox<>();
    private final JSpinner quantiteSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
    private final JTextField frequenceField = new JTextField(16);
    private final JSpinner dureeSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
    private final DefaultTableModel ordonnanceModel = new DefaultTableModel(
            new Object[]{"ID", "Consultation", "Créée le", "Émise le", "Statut"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final DefaultTableModel prescriptionModel = new DefaultTableModel(
            new Object[]{"ID", "Médicament", "Quantité", "Fréquence", "Durée (jours)"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable ordonnanceTable = new JTable(ordonnanceModel);
    private final JTable prescriptionTable = new JTable(prescriptionModel);
    private final JButton createButton = Theme.primaryButton("Créer le brouillon");
    private final JButton addButton = Theme.secondaryButton("Ajouter la prescription");
    private final JButton removeButton = Theme.secondaryButton("Retirer la prescription");
    private final JButton emitButton = Theme.primaryButton("Émettre l'ordonnance");
    private final JButton printButton = Theme.secondaryButton("Aperçu / imprimer");
    private Long selectedOrdonnanceId;
    private OrdonnanceStatut selectedStatut;

    public OrdonnanceView(OrdonnanceController controller, PatientController patients) {
        this.controller = controller;
        this.patientConsultationPicker = new PatientConsultationPicker(patients, controller::findValidatedConsultationsForPatient);
        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(18, 18, 18, 18));
        add(buildCreatePanel(), BorderLayout.NORTH);
        add(buildTables(), BorderLayout.CENTER);
        add(buildPrescriptionPanel(), BorderLayout.SOUTH);
        ordonnanceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        prescriptionTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ordonnanceTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) selectOrdonnance();
        });
        prescriptionTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) updateActions();
        });
        createButton.addActionListener(event -> createDraft());
        addButton.addActionListener(event -> addPrescription());
        removeButton.addActionListener(event -> removePrescription());
        emitButton.addActionListener(event -> emit());
        printButton.addActionListener(event -> previewAndPrint());
        loadInitialData();
    }

    private JPanel buildCreatePanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(Theme.cardBorder());
        panel.add(patientConsultationPicker, BorderLayout.CENTER);
        panel.add(createButton, BorderLayout.EAST);
        return panel;
    }

    private JSplitPane buildTables() {
        JPanel ordonnancePanel = titledTable("Ordonnances", ordonnanceTable);
        JPanel prescriptionPanel = titledTable("Prescriptions de l'ordonnance sélectionnée", prescriptionTable);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, ordonnancePanel, prescriptionPanel);
        split.setResizeWeight(0.5);
        split.setBorder(null);
        return split;
    }

    private JPanel titledTable(String title, JTable table) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(Theme.cardBorder());
        JLabel label = new JLabel(title);
        label.setFont(Theme.font(Font.BOLD, 14));
        label.setForeground(Theme.PRIMARY);
        panel.add(label, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildPrescriptionPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(Theme.cardBorder());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        addField(panel, c, 0, "Médicament actif :", medicamentCombo);
        addField(panel, c, 1, "Quantité :", quantiteSpinner);
        addField(panel, c, 2, "Fréquence :", frequenceField);
        addField(panel, c, 3, "Durée (jours) :", dureeSpinner);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(removeButton);
        actions.add(addButton);
        actions.add(emitButton);
        actions.add(printButton);
        c.gridx = 0; c.gridy = 4; c.gridwidth = 2; c.weightx = 1;
        panel.add(actions, c);
        return panel;
    }

    private void addField(JPanel panel, GridBagConstraints c, int row, String label, JComponent field) {
        c.gridx = 0; c.gridy = row; c.gridwidth = 1; c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1; c.weightx = 1;
        panel.add(field, c);
    }

    private void loadInitialData() {
        setBusy(true);
        new SwingWorker<InitialData, Void>() {
            @Override protected InitialData doInBackground() {
                return new InitialData(controller.findAll(), controller.findActiveMedicaments());
            }
            @Override protected void done() {
                setBusy(false);
                try {
                    InitialData data = get();
                    displayOrdonnances(data.ordonnances());
                    displayMedicaments(data.medicaments());
                } catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void displayOrdonnances(List<Ordonnance> ordonnances) {
        ordonnanceModel.setRowCount(0);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        for (Ordonnance ordonnance : ordonnances) {
            ordonnanceModel.addRow(new Object[]{ordonnance.id(), ordonnance.consultationId(),
                    format(ordonnance.dateCreation(), formatter), format(ordonnance.dateEmission(), formatter),
                    ordonnance.statut().name()});
        }
    }

    private void displayMedicaments(List<Medicament> medicaments) {
        medicamentCombo.removeAllItems();
        for (Medicament medicament : medicaments) medicamentCombo.addItem(medicament);
        medicamentCombo.setRenderer((list, value, index, selected, focus) -> {
            JLabel label = new JLabel(value == null ? "" : value.nom() + " — " + value.forme());
            if (selected) { label.setOpaque(true); label.setBackground(list.getSelectionBackground());
                label.setForeground(list.getSelectionForeground()); }
            return label;
        });
    }

    private void selectOrdonnance() {
        int row = ordonnanceTable.getSelectedRow();
        if (row < 0) {
            selectedOrdonnanceId = null;
            selectedStatut = null;
            prescriptionModel.setRowCount(0);
            updateActions();
            return;
        }
        selectedOrdonnanceId = ((Number) ordonnanceModel.getValueAt(row, 0)).longValue();
        selectedStatut = OrdonnanceStatut.valueOf((String) ordonnanceModel.getValueAt(row, 4));
        updateActions();
        loadPrescriptions(selectedOrdonnanceId);
    }

    private void loadPrescriptions(Long ordonnanceId) {
        setBusy(true);
        new SwingWorker<List<Prescription>, Void>() {
            @Override protected List<Prescription> doInBackground() { return controller.findPrescriptions(ordonnanceId); }
            @Override protected void done() {
                setBusy(false);
                try {
                    prescriptionModel.setRowCount(0);
                    for (Prescription prescription : get()) {
                        prescriptionModel.addRow(new Object[]{prescription.id(), prescription.nomMedicamentSnapshot(),
                                prescription.quantite(), prescription.frequence(), prescription.dureeJours()});
                    }
                } catch (Exception e) { showError(e); }
                updateActions();
            }
        }.execute();
    }

    private void createDraft() {
        Long patientId = patientConsultationPicker.selectedPatientId();
        Long consultationId = patientConsultationPicker.selectedConsultationId();
        if (patientId == null || consultationId == null) { showError("Sélectionnez un patient et une consultation validée."); return; }
        setBusy(true);
        new SwingWorker<Ordonnance, Void>() {
            @Override protected Ordonnance doInBackground() { return controller.createDraftForPatient(patientId, consultationId); }
            @Override protected void done() {
                setBusy(false);
                try { get(); loadInitialData(); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void addPrescription() {
        if (selectedOrdonnanceId == null || !(medicamentCombo.getSelectedItem() instanceof Medicament medicament)) return;
        Long ordonnanceId = selectedOrdonnanceId;
        int quantite = (Integer) quantiteSpinner.getValue();
        String frequence = frequenceField.getText();
        int duree = (Integer) dureeSpinner.getValue();
        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                controller.addPrescription(ordonnanceId, medicament.id(), quantite, frequence, duree);
                return null;
            }
            @Override protected void done() {
                setBusy(false);
                try { get(); frequenceField.setText(""); loadPrescriptions(ordonnanceId); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void removePrescription() {
        int row = prescriptionTable.getSelectedRow();
        if (row < 0 || selectedOrdonnanceId == null) return;
        Long prescriptionId = ((Number) prescriptionModel.getValueAt(row, 0)).longValue();
        Long ordonnanceId = selectedOrdonnanceId;
        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                controller.removePrescription(ordonnanceId, prescriptionId);
                return null;
            }
            @Override protected void done() {
                setBusy(false);
                try { get(); loadPrescriptions(ordonnanceId); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void emit() {
        if (selectedOrdonnanceId == null) return;
        Long ordonnanceId = selectedOrdonnanceId;
        setBusy(true);
        new SwingWorker<Ordonnance, Void>() {
            @Override protected Ordonnance doInBackground() { return controller.emit(ordonnanceId); }
            @Override protected void done() {
                setBusy(false);
                try { get(); loadInitialData(); loadPrescriptions(ordonnanceId); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void previewAndPrint() {
        if (selectedOrdonnanceId == null || selectedStatut != OrdonnanceStatut.EMIS) return;
        Long ordonnanceId = selectedOrdonnanceId;
        setBusy(true);
        new SwingWorker<PrintDocument, Void>() {
            @Override protected PrintDocument doInBackground() { return controller.preparePrint(ordonnanceId); }
            @Override protected void done() {
                setBusy(false);
                try { printEngine.preview(OrdonnanceView.this, get()); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void updateActions() {
        boolean editable = selectedOrdonnanceId != null && selectedStatut == OrdonnanceStatut.BROUILLON;
        addButton.setEnabled(editable);
        removeButton.setEnabled(editable && prescriptionTable.getSelectedRow() >= 0);
        emitButton.setEnabled(editable);
        printButton.setEnabled(selectedOrdonnanceId != null && selectedStatut == OrdonnanceStatut.EMIS);
    }

    private void setBusy(boolean busy) {
        createButton.setEnabled(!busy);
        addButton.setEnabled(!busy && selectedOrdonnanceId != null && selectedStatut == OrdonnanceStatut.BROUILLON);
        removeButton.setEnabled(!busy && selectedOrdonnanceId != null && selectedStatut == OrdonnanceStatut.BROUILLON
                && prescriptionTable.getSelectedRow() >= 0);
        emitButton.setEnabled(!busy && selectedOrdonnanceId != null && selectedStatut == OrdonnanceStatut.BROUILLON);
        printButton.setEnabled(!busy && selectedOrdonnanceId != null && selectedStatut == OrdonnanceStatut.EMIS);
    }

    private String format(java.time.LocalDateTime value, DateTimeFormatter formatter) {
        return value == null ? "—" : formatter.format(value);
    }

    private void showError(Exception exception) {
        Throwable cause = exception.getCause() == null ? exception : exception.getCause();
        showError(cause.getMessage());
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
