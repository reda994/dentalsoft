package ma.dentalsoft.ui.view.patient;

import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.dto.patient.request.PatientSortField;
import ma.dentalsoft.dto.patient.request.SortDirection;
import ma.dentalsoft.dto.patient.response.PatientSummaryDto;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;

import javax.swing.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

/** Shared patient → eligible consultation selector used by M5 document forms. */
public final class PatientConsultationPicker extends JPanel {
    private record PatientChoice(PatientSummaryDto patient) {
        @Override public String toString() { return patient.id() + " — " + patient.prenom() + " " + patient.nom(); }
    }
    private final PatientController patients;
    private final Function<Long, List<ConsultationDTO>> consultationsForPatient;
    private final JComboBox<PatientChoice> patientCombo = new JComboBox<>();
    private final JComboBox<ConsultationDTO> consultationCombo = new JComboBox<>();
    private final JButton refresh = new JButton("Actualiser patients");
    private boolean loadingPatients;

    public PatientConsultationPicker(PatientController patients,
                                     Function<Long, List<ConsultationDTO>> consultationsForPatient) {
        this.patients = patients;
        this.consultationsForPatient = consultationsForPatient;
        setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; add(new JLabel("Patient :"), c);
        c.gridx = 1; c.weightx = 1; add(patientCombo, c);
        c.gridx = 2; c.weightx = 0; add(refresh, c);
        c.gridx = 0; c.gridy = 1; add(new JLabel("Consultation validée :"), c);
        c.gridx = 1; c.gridwidth = 2; c.weightx = 1; add(consultationCombo, c);
        patientCombo.addActionListener(event -> loadConsultations());
        refresh.addActionListener(event -> loadPatients());
        loadPatients();
    }

    public Long selectedPatientId() {
        PatientChoice selected = (PatientChoice) patientCombo.getSelectedItem();
        return selected == null ? null : selected.patient().id();
    }

    public Long selectedConsultationId() {
        ConsultationDTO selected = (ConsultationDTO) consultationCombo.getSelectedItem();
        return selected == null ? null : selected.idConsultation();
    }

    public int patientCount() { return patientCombo.getItemCount(); }
    public int consultationCount() { return consultationCombo.getItemCount(); }

    public void selectPatient(Long id) {
        for (int i = 0; i < patientCombo.getItemCount(); i++) {
            PatientChoice choice = patientCombo.getItemAt(i);
            if (id != null && id.equals(choice.patient().id())) {
                patientCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void loadPatients() {
        if (loadingPatients) return;
        loadingPatients = true;
        refresh.setEnabled(false);
        new SwingWorker<List<PatientSummaryDto>, Void>() {
            @Override protected List<PatientSummaryDto> doInBackground() {
                return patients.search("", false, 0, 200, PatientSortField.NOM, SortDirection.ASC).elements();
            }
            @Override protected void done() {
                try {
                    Long prior = selectedPatientId();
                    patientCombo.removeAllItems();
                    for (PatientSummaryDto patient : get()) if (!patient.archive())
                        patientCombo.addItem(new PatientChoice(patient));
                    if (prior != null) selectPatient(prior);
                    if (patientCombo.getSelectedItem() == null && patientCombo.getItemCount() > 0)
                        patientCombo.setSelectedIndex(0);
                } catch (Exception exception) {
                    showError("Chargement des patients impossible", exception);
                } finally {
                    loadingPatients = false;
                    refresh.setEnabled(true);
                }
            }
        }.execute();
    }

    private void loadConsultations() {
        consultationCombo.removeAllItems();
        Long patientId = selectedPatientId();
        if (patientId == null) return;
        patientCombo.setEnabled(false);
        new SwingWorker<List<ConsultationDTO>, Void>() {
            @Override protected List<ConsultationDTO> doInBackground() {
                return consultationsForPatient.apply(patientId);
            }
            @Override protected void done() {
                try {
                    for (ConsultationDTO consultation : get()) consultationCombo.addItem(consultation);
                } catch (Exception exception) {
                    showError("Chargement des consultations impossibles", exception);
                } finally {
                    patientCombo.setEnabled(true);
                }
            }
        }.execute();
    }

    private void showError(String title, Exception exception) {
        Throwable cause = exception.getCause() == null ? exception : exception.getCause();
        JOptionPane.showMessageDialog(this, cause.getMessage(), title, JOptionPane.WARNING_MESSAGE);
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (patientCombo != null) patientCombo.setEnabled(enabled);
        if (consultationCombo != null) consultationCombo.setEnabled(enabled);
        if (refresh != null) refresh.setEnabled(enabled);
    }
}
