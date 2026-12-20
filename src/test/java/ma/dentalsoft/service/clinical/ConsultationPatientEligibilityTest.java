package ma.dentalsoft.service.clinical;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.clinical.Consultation;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.patient.Patient;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.repository.api.clinical.ConsultationRepo;
import ma.dentalsoft.service.clinical.impl.ConsultationServiceImpl;
import ma.dentalsoft.service.clinical.impl.ValidatedConsultationLookup;
import ma.dentalsoft.service.patient.api.PatientService;
import ma.dentalsoft.service.shared.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ConsultationPatientEligibilityTest {
    private final FakeConsultationRepo consultations = new FakeConsultationRepo();
    private final FakePatientService patients = new FakePatientService();
    private ConsultationServiceImpl service;

    @BeforeEach void setUp() {
        SessionManager.setSession(principal(List.of("CLINICAL_READ", "PATIENT_READ")));
        Connection connection = (Connection) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class[]{Connection.class}, (proxy, method, args) -> method.getName().equals("getAutoCommit") ? false : null);
        service = new ConsultationServiceImpl(consultations, patients, new JdbcTransactionManager(connection));
        consultations.byPatient.put(10L, List.of(consultation(1L, 100L), consultation(2L, 100L)));
    }

    @AfterEach void clear() { SessionManager.clear(); }

    @Test void returnsNoOptionsForPatientWithoutValidatedConsultations() {
        assertTrue(service.findValidatedByPatientId(11L).isEmpty());
    }

    @Test void returnsAllValidatedConsultationsForSelectedPatient() {
        var options = service.findValidatedByPatientId(10L);
        assertEquals(List.of(1L, 2L), options.stream().map(x -> x.idConsultation()).toList());
    }

    @Test void patientChangeReturnsOnlyThatPatientsConsultationsAndPreventsMismatches() {
        consultations.byPatient.put(12L, List.of(consultation(3L, 120L)));
        var lookup = new ValidatedConsultationLookup(service);
        assertTrue(lookup.belongsToPatientAndIsValidated(1L, 10L));
        assertFalse(lookup.belongsToPatientAndIsValidated(1L, 12L));
        assertFalse(lookup.belongsToPatientAndIsValidated(99L, 10L));
        assertEquals(3L, lookup.findValidatedForPatient(12L).getFirst().idConsultation());
    }

    @Test void archivedPatientAndInsufficientPermissionsAreRejected() {
        patients.archived = true;
        assertThrows(ServiceException.class, () -> service.findValidatedByPatientId(10L));
        patients.archived = false;
        SessionManager.setSession(principal(List.of("CLINICAL_READ")));
        assertThrows(ServiceException.class, () -> service.findValidatedByPatientId(10L));
        SessionManager.setSession(principal(List.of("PATIENT_READ")));
        assertThrows(ServiceException.class, () -> service.findValidatedByPatientId(10L));
    }

    private static Consultation consultation(long id, long dossier) {
        return new Consultation(id, dossier, 4L, null, java.time.LocalDateTime.now(), "", "VALIDEE");
    }
    private static UserPrincipal principal(List<String> privileges) {
        return new UserPrincipal(4L, "Médecin test", "doc@test", "doc", RoleType.MEDECIN,
                null, privileges, null, null, List.of(RoleType.MEDECIN));
    }

    private static final class FakeConsultationRepo implements ConsultationRepo {
        private final Map<Long, List<Consultation>> byPatient = new HashMap<>();
        public List<Consultation> findValidatedByPatientId(long patientId) { return byPatient.getOrDefault(patientId, List.of()); }
        public java.util.Optional<Long> findPatientIdByDossierId(Long id) { return Optional.empty(); }
        public List<Consultation> findAll() { return List.of(); }
        public List<Consultation> findValidated() { return byPatient.values().stream().flatMap(List::stream).toList(); }
        public Optional<Consultation> findById(Long id) { return Optional.empty(); }
        public Consultation save(Consultation consultation) { return consultation; }
        public boolean update(Consultation consultation) { return false; }
        public boolean validateById(Long id) { return false; }
    }

    private static final class FakePatientService implements PatientService {
        private boolean archived;
        public Patient findNonArchivedById(long id) {
            if (!SessionManager.hasPrivilege("PATIENT_READ")) throw new ServiceException("PATIENT_READ requis");
            if (archived) throw new ServiceException("Patient archivé");
            return new Patient(id, "Nom", "Prénom", null, null, null, null, null, null, null, null, null,
                    null, null, null, null, false, null);
        }
        public long dossierIdForPatient(long id) { return id * 10; }
        public ma.dentalsoft.dto.patient.response.PatientDetailsDto findById(long id) { throw new UnsupportedOperationException(); }
        public ma.dentalsoft.dto.patient.response.PatientPageDto search(String q, boolean a, int p, int s,
                ma.dentalsoft.dto.patient.request.PatientSortField f, ma.dentalsoft.dto.patient.request.SortDirection d) { throw new UnsupportedOperationException(); }
        public ma.dentalsoft.dto.patient.response.PatientStatisticsDto statistics() { throw new UnsupportedOperationException(); }
        public ma.dentalsoft.dto.patient.response.PatientDetailsDto update(long id, ma.dentalsoft.dto.patient.request.PatientUpdateRequest r) { throw new UnsupportedOperationException(); }
        public void archive(long id) { throw new UnsupportedOperationException(); }
        public void unarchive(long id) { throw new UnsupportedOperationException(); }
        public ma.dentalsoft.dto.patient.response.DossierMedicalDto getDossier(long id) { throw new UnsupportedOperationException(); }
    }
}
