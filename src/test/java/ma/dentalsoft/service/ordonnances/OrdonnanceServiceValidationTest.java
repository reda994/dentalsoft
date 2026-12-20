package ma.dentalsoft.service.ordonnances;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.medicaments.Medicament;
import ma.dentalsoft.domain.ordonnances.Ordonnance;
import ma.dentalsoft.domain.ordonnances.OrdonnanceStatut;
import ma.dentalsoft.domain.ordonnances.Prescription;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.repository.api.medicaments.MedicamentRepo;
import ma.dentalsoft.repository.api.ordonnances.OrdonnanceRepo;
import ma.dentalsoft.service.ordonnances.api.ConsultationLookup;
import ma.dentalsoft.service.ordonnances.impl.OrdonnanceServiceImpl;
import ma.dentalsoft.service.shared.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrdonnanceServiceValidationTest {
    private final FakeOrdonnanceRepo ordonnances = new FakeOrdonnanceRepo();
    private final MedicamentRepo medicaments = new MedicamentRepo() {
        private final List<Medicament> values = new ArrayList<>(List.of(
                new Medicament(7L, "Amoxicilline", "gélule", "amoxicilline", true),
                new Medicament(8L, "Ancien", "comprimé", "x", false)));
        public List<Medicament> findAll() { return values; }
        public Medicament save(Medicament value) { values.add(value); return value; }
        public boolean update(Medicament value) { return false; }
        public boolean deactivate(Long id) { return false; }
    };
    private OrdonnanceServiceImpl service;

    @BeforeEach void setUp() {
        SessionManager.setSession(new UserPrincipal(4L, "Médecin test", "m@x.test", "doc",
                RoleType.MEDECIN, null, List.of("CLINICAL_WRITE"), null, LocalDateTime.now(), List.of(RoleType.MEDECIN)));
        var connection = (java.sql.Connection) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class[]{java.sql.Connection.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getAutoCommit" -> false;
                    case "isClosed" -> false;
                    default -> null;
                });
        service = new OrdonnanceServiceImpl(ordonnances, medicaments, new Lookup(),
                new JdbcTransactionManager(connection));
    }

    @AfterEach void clearSession() { SessionManager.clear(); }

    @Test void acceptsValidLinesAndMultipleMedications() {
        service.addPrescription(2L, 7L, 2, "1 par jour", 5);
        service.addPrescription(2L, 7L, 1, "matin", 3);
        assertEquals(2, ordonnances.lines.size());
    }

    @Test void rejectsInvalidLineDataAtInsertion() {
        assertThrows(ServiceException.class, () -> service.addPrescription(2L, 7L, 0, "daily", 1));
        assertThrows(ServiceException.class, () -> service.addPrescription(2L, 7L, -1, "daily", 1));
        assertThrows(ServiceException.class, () -> service.addPrescription(2L, 7L, 1, " ", 1));
        assertThrows(ServiceException.class, () -> service.addPrescription(2L, 7L, 1, "daily", 0));
        assertThrows(ServiceException.class, () -> service.addPrescription(2L, 7L, 1, "daily", -1));
        assertTrue(ordonnances.lines.isEmpty());
    }

    @Test void rejectsInactiveMedicationAndInvalidConsultation() {
        assertThrows(ServiceException.class, () -> service.addPrescription(2L, 8L, 1, "daily", 1));
        assertThrows(ServiceException.class, () -> service.createDraft(11L));
        assertEquals(0, ordonnances.insertCount);
    }

    @Test void issuedPrescriptionCannotBeChanged() {
        ordonnances.status = OrdonnanceStatut.EMIS;
        assertThrows(ServiceException.class, () -> service.addPrescription(2L, 7L, 1, "daily", 1));
        assertThrows(ServiceException.class, () -> service.removePrescription(2L, 1L));
        assertThrows(ServiceException.class, () -> service.emit(2L));
    }

    @Test void createDraftRequiresValidatedConsultationBelongingToSelectedPatient() {
        assertThrows(ServiceException.class, () -> service.createDraftForPatient(99L, 12L));
        assertEquals(0, ordonnances.insertCount);
        service.createDraftForPatient(10L, 12L);
        assertEquals(1, ordonnances.insertCount);
    }

    private static final class Lookup implements ConsultationLookup {
        public boolean exists(Long id) { return id != null && id == 12L; }
        public List<ma.dentalsoft.dto.clinical.ConsultationDTO> findValidatedForPatient(Long patientId) {
            return patientId != null && patientId == 10L ? List.of(
                    new ma.dentalsoft.dto.clinical.ConsultationDTO(12L, 100L, 4L, null,
                            LocalDateTime.now(), "", "VALIDEE")) : List.of();
        }
        public boolean belongsToPatientAndIsValidated(Long consultationId, Long patientId) {
            return Long.valueOf(12L).equals(consultationId) && Long.valueOf(10L).equals(patientId);
        }
    }

    private static final class FakeOrdonnanceRepo implements OrdonnanceRepo {
        private final List<Prescription> lines = new ArrayList<>();
        private int insertCount;
        private OrdonnanceStatut status = OrdonnanceStatut.BROUILLON;
        public List<Ordonnance> findAll() { return List.of(); }
        public Ordonnance findById(Long id) { return new Ordonnance(id, 12L, LocalDateTime.now(), null, status); }
        public Ordonnance findByIdForUpdate(Long id) { return findById(id); }
        public Ordonnance createDraft(Long id) { insertCount++; return findById(1L); }
        public List<Prescription> findPrescriptions(Long id) { return lines; }
        public boolean addPrescription(Long id, Prescription p) { lines.add(p); return true; }
        public boolean removePrescription(Long id, Long prescriptionId) { return false; }
        public int freezePrescriptionNames(Long id) { return lines.size(); }
        public boolean markIssued(Long id, LocalDateTime date) { return true; }
    }
}
