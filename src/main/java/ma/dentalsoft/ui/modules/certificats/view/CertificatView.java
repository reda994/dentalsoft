package ma.dentalsoft.ui.modules.certificats.view;

import ma.dentalsoft.domain.certificats.Certificat;
import ma.dentalsoft.domain.certificats.CertificatStatut;
import ma.dentalsoft.domain.printing.PrintDocument;
import ma.dentalsoft.ui.modules.certificats.controller.api.CertificatController;
import ma.dentalsoft.ui.view.palette.Theme;
import ma.dentalsoft.ui.view.printing.HtmlPrintEngine;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;
import ma.dentalsoft.ui.view.patient.PatientConsultationPicker;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class CertificatView extends JPanel {
    private final CertificatController controller;
    private final HtmlPrintEngine printEngine = new HtmlPrintEngine();
    private final PatientConsultationPicker patientConsultationPicker;
    private final JTextField dateDebutField = new JTextField(10);
    private final JTextField dateFinField = new JTextField(10);
    private final JTextField motifField = new JTextField(36);
    private final JLabel dureeLabel = new JLabel("Durée : —");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Consultation", "Patient", "Médecin", "Début", "Fin", "Durée", "Statut"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final JButton createButton = Theme.primaryButton("Créer brouillon");
    private final JButton updateButton = Theme.secondaryButton("Enregistrer les changements");
    private final JButton emitButton = Theme.primaryButton("Émettre");
    private final JButton printButton = Theme.secondaryButton("Aperçu / imprimer");
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private List<Certificat> certificats = List.of();
    private Long selectedId;
    private CertificatStatut selectedStatut;

    public CertificatView(CertificatController controller, PatientController patients) {
        this.controller = controller;
        this.patientConsultationPicker = new PatientConsultationPicker(patients, controller::findValidatedConsultationsForPatient);
        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(18, 18, 18, 18));
        add(buildForm(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildActions(), BorderLayout.SOUTH);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) selectCertificat();
        });
        dateDebutField.getDocument().addDocumentListener(dateListener());
        dateFinField.getDocument().addDocumentListener(dateListener());
        createButton.addActionListener(event -> createDraft());
        updateButton.addActionListener(event -> updateDraft());
        emitButton.addActionListener(event -> emit());
        printButton.addActionListener(event -> previewAndPrint());
        loadCertificates();
    }

    private JPanel buildForm() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(Theme.cardBorder());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 7, 5, 7);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; c.weightx = 0;
        panel.add(new JLabel("Patient et consultation :"), c);
        c.gridx = 1; c.weightx = 1;
        panel.add(patientConsultationPicker, c);
        addField(panel, c, 1, "Date début (jj/MM/aaaa) :", dateDebutField);
        addField(panel, c, 2, "Date fin (jj/MM/aaaa) :", dateFinField);
        addField(panel, c, 3, "Motif :", motifField);
        c.gridx = 0; c.gridy = 4; c.gridwidth = 2;
        panel.add(dureeLabel, c);
        return panel;
    }

    private void addField(JPanel panel, GridBagConstraints c, int row, String label, JTextField field) {
        c.gridx = 0; c.gridy = row; c.gridwidth = 1; c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1; c.weightx = 1;
        panel.add(field, c);
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(createButton);
        actions.add(updateButton);
        actions.add(emitButton);
        actions.add(printButton);
        return actions;
    }

    private DocumentListener dateListener() {
        return new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { updateDuration(); }
            @Override public void removeUpdate(DocumentEvent event) { updateDuration(); }
            @Override public void changedUpdate(DocumentEvent event) { updateDuration(); }
        };
    }

    private void updateDuration() {
        try {
            LocalDate start = parseDate(dateDebutField.getText());
            LocalDate end = parseDate(dateFinField.getText());
            if (end.isBefore(start)) {
                dureeLabel.setText("Durée : dates invalides");
                return;
            }
            dureeLabel.setText("Durée : " + (ChronoUnit.DAYS.between(start, end) + 1) + " jour(s)");
        } catch (DateTimeParseException e) {
            dureeLabel.setText("Durée : —");
        }
    }

    private void loadCertificates() {
        setBusy(true);
        new SwingWorker<List<Certificat>, Void>() {
            @Override protected List<Certificat> doInBackground() { return controller.findAll(); }
            @Override protected void done() {
                setBusy(false);
                try {
                    certificats = get();
                    displayCertificates();
                } catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void displayCertificates() {
        tableModel.setRowCount(0);
        for (Certificat certificat : certificats) {
            tableModel.addRow(new Object[]{certificat.id(), certificat.consultationId(),
                    certificat.patientNomComplet(), certificat.medecinNomComplet(),
                    dateFormatter.format(certificat.dateDebut()), dateFormatter.format(certificat.dateFin()),
                    certificat.dureeJours() + " jour(s)", certificat.statut().name()});
        }
    }

    private void selectCertificat() {
        int row = table.getSelectedRow();
        if (row < 0) {
            clearSelection();
            return;
        }
        selectedId = ((Number) tableModel.getValueAt(row, 0)).longValue();
        Certificat certificat = certificats.stream().filter(value -> value.id().equals(selectedId)).findFirst().orElse(null);
        if (certificat == null) return;
        selectedStatut = certificat.statut();
        dateDebutField.setText(dateFormatter.format(certificat.dateDebut()));
        dateFinField.setText(dateFormatter.format(certificat.dateFin()));
        motifField.setText(certificat.motif() == null ? "" : certificat.motif());
        patientConsultationPicker.setEnabled(false);
        updateActions();
    }

    private void createDraft() {
        Long patientId = patientConsultationPicker.selectedPatientId();
        Long consultationId = patientConsultationPicker.selectedConsultationId();
        if (patientId == null || consultationId == null) { showError("Sélectionnez un patient et une consultation validée."); return; }
        LocalDate start;
        LocalDate end;
        try { start = parseDate(dateDebutField.getText()); end = parseDate(dateFinField.getText()); }
        catch (DateTimeParseException e) { showError("Saisissez les dates au format jj/MM/aaaa"); return; }
        setBusy(true);
        new SwingWorker<Certificat, Void>() {
            @Override protected Certificat doInBackground() {
                return controller.createDraftForPatient(patientId, consultationId, start, end, motifField.getText());
            }
            @Override protected void done() {
                setBusy(false);
                try { get(); clearSelection(); loadCertificates(); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void updateDraft() {
        if (selectedId == null) return;
        LocalDate start;
        LocalDate end;
        try { start = parseDate(dateDebutField.getText()); end = parseDate(dateFinField.getText()); }
        catch (DateTimeParseException e) { showError("Saisissez les dates au format jj/MM/aaaa"); return; }
        Long id = selectedId;
        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                controller.updateDraft(id, start, end, motifField.getText());
                return null;
            }
            @Override protected void done() {
                setBusy(false);
                try { get(); clearSelection(); loadCertificates(); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void emit() {
        if (selectedId == null) return;
        Long id = selectedId;
        setBusy(true);
        new SwingWorker<Certificat, Void>() {
            @Override protected Certificat doInBackground() { return controller.emit(id); }
            @Override protected void done() {
                setBusy(false);
                try { get(); clearSelection(); loadCertificates(); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void previewAndPrint() {
        if (selectedId == null || selectedStatut != CertificatStatut.EMIS) return;
        Long id = selectedId;
        setBusy(true);
        new SwingWorker<PrintDocument, Void>() {
            @Override protected PrintDocument doInBackground() { return controller.preparePrint(id); }
            @Override protected void done() {
                setBusy(false);
                try { printEngine.preview(CertificatView.this, get()); }
                catch (Exception e) { showError(e); }
            }
        }.execute();
    }

    private void clearSelection() {
        selectedId = null;
        selectedStatut = null;
        table.clearSelection();
        patientConsultationPicker.setEnabled(true);
        dateDebutField.setText("");
        dateFinField.setText("");
        motifField.setText("");
        updateDuration();
        updateActions();
    }

    private void updateActions() {
        boolean draft = selectedId != null && selectedStatut == CertificatStatut.BROUILLON;
        boolean issued = selectedId != null && selectedStatut == CertificatStatut.EMIS;
        updateButton.setEnabled(draft);
        emitButton.setEnabled(draft);
        printButton.setEnabled(issued);
        patientConsultationPicker.setEnabled(selectedId == null);
    }

    private void setBusy(boolean busy) {
        createButton.setEnabled(!busy);
        updateButton.setEnabled(!busy && selectedId != null && selectedStatut == CertificatStatut.BROUILLON);
        emitButton.setEnabled(!busy && selectedId != null && selectedStatut == CertificatStatut.BROUILLON);
        printButton.setEnabled(!busy && selectedId != null && selectedStatut == CertificatStatut.EMIS);
    }

    private LocalDate parseDate(String value) {
        return LocalDate.parse(value == null ? "" : value.trim(), dateFormatter);
    }

    private void showError(Exception exception) {
        Throwable cause = exception.getCause() == null ? exception : exception.getCause();
        String message = cause.getMessage() == null ? "Une erreur est survenue" : cause.getMessage();
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
