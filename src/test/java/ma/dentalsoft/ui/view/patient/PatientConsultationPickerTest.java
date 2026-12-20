package ma.dentalsoft.ui.view.patient;

import ma.dentalsoft.domain.clinical.Consultation;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.patient.Antecedent;
import ma.dentalsoft.domain.patient.DossierAntecedent;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.dto.patient.request.*;
import ma.dentalsoft.dto.patient.response.*;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class PatientConsultationPickerTest {
    @Test void loadsPatientsAndChangesEligibleConsultationOptionsWithPatient() throws Exception {
        PatientController patients = new FakePatients();
        AtomicReference<Long> requestedPatient = new AtomicReference<>();
        AtomicReference<PatientConsultationPicker> pickerRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> pickerRef.set(new PatientConsultationPicker(patients, patientId -> {
            requestedPatient.set(patientId);
            if (patientId == 1L) return List.of(consultation(10L), consultation(11L));
            return List.of(consultation(20L));
        })));
        PatientConsultationPicker picker = pickerRef.get();
        await(() -> picker.patientCount() == 2 && picker.consultationCount() == 2);
        assertEquals(1L, picker.selectedPatientId());
        assertEquals(10L, picker.selectedConsultationId());
        SwingUtilities.invokeAndWait(() -> picker.selectPatient(2L));
        await(() -> Long.valueOf(2L).equals(requestedPatient.get()) && picker.consultationCount() == 1);
        assertEquals(20L, picker.selectedConsultationId());
    }

    private static ConsultationDTO consultation(long id) {
        return new ConsultationDTO(id, 100L, 4L, null, LocalDateTime.now(), "", "VALIDEE");
    }

    private static void await(java.util.function.BooleanSupplier condition) throws Exception {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) return;
            Thread.sleep(20);
        }
        fail("Asynchronous patient/consultation picker did not finish loading");
    }

    private static final class FakePatients implements PatientController {
        public PatientPageDto search(String q, boolean archived, int page, int size, PatientSortField sort, SortDirection direction) {
            return new PatientPageDto(List.of(
                    new PatientSummaryDto(1L, "Alpha", "Alice", LocalDate.of(1990, 1, 1), 36, null, null, false),
                    new PatientSummaryDto(2L, "Beta", "Bob", LocalDate.of(1991, 1, 1), 35, null, null, false)),
                    0, 200, 2, 1);
        }
        public PatientStatisticsDto statistics() { throw new UnsupportedOperationException(); }
        public DossierMedicalDto dossierReference(long patientId) { throw new UnsupportedOperationException(); }
        public PatientDetailsDto create(PatientCreateRequest request) { throw new UnsupportedOperationException(); }
        public PatientDetailsDto findById(long id) { throw new UnsupportedOperationException(); }
        public long dossierIdForPatient(long id) { return id * 100; }
        public DossierMedicalDto getDossier(long patientId) { throw new UnsupportedOperationException(); }
        public PatientDetailsDto update(long id, PatientUpdateRequest request) { throw new UnsupportedOperationException(); }
        public void archive(long id) { throw new UnsupportedOperationException(); }
        public void unarchive(long id) { throw new UnsupportedOperationException(); }
        public List<Antecedent> antecedentCatalog() { return List.of(); }
        public List<Antecedent> antecedentCatalogIncludingInactive() { return List.of(); }
        public Antecedent createAntecedentCatalogItem(AntecedentCatalogRequest request) { throw new UnsupportedOperationException(); }
        public Antecedent updateAntecedentCatalogItem(long id, AntecedentCatalogRequest request) { throw new UnsupportedOperationException(); }
        public List<DossierAntecedent> patientAntecedents(long patientId, boolean inactive) { return List.of(); }
        public void associateAntecedent(long patientId, long antecedentId, String risk, String comment) {}
        public void deactivateAntecedent(long patientId, long antecedentId) {}
        public void deactivateAntecedentCatalogItem(long antecedentId) {}
        public void setAntecedentCatalogItemActive(long antecedentId, boolean active) { throw new UnsupportedOperationException(); }
        public PatientClinicalDataDto patientClinicalData(long patientId) { throw new UnsupportedOperationException(); }
        public PatientClinicalDataDto updatePatientClinicalData(long patientId, PatientClinicalDataUpdateRequest request) { throw new UnsupportedOperationException(); }
        public List<PatientMedicalHistoryItemDto> medicalHistory(long patientId) { return List.of(); }
    }
}
