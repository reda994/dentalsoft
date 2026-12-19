package ma.dentalsoft.service.patient.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.enums.Sexe;
import ma.dentalsoft.domain.patient.DossierMedical;
import ma.dentalsoft.domain.patient.Patient;
import ma.dentalsoft.domain.patient.PatientStatistics;
import ma.dentalsoft.dto.patient.request.PatientCreateRequest;
import ma.dentalsoft.dto.patient.request.PatientUpdateRequest;
import ma.dentalsoft.dto.patient.request.PatientClinicalDataUpdateRequest;
import ma.dentalsoft.dto.patient.request.PatientSortField;
import ma.dentalsoft.dto.patient.request.SortDirection;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.repository.api.patient.DossierMedicalRepo;
import ma.dentalsoft.repository.api.patient.PatientRepo;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PatientServiceImplTest {
    private TransactionState transactionState;
    private FakePatientRepo patients;
    private FakeDossierRepo dossiers;
    private PatientServiceImpl service;

    @BeforeEach void setUp() {
        SessionManager.setSession(principal("PATIENT_CREATE", "PATIENT_READ", "PATIENT_UPDATE", "PATIENT_ARCHIVE"));
        transactionState = new TransactionState();
        patients = new FakePatientRepo();
        dossiers = new FakeDossierRepo();
        service = new PatientServiceImpl(patients, dossiers, new JdbcTransactionManager(connection(transactionState)));
    }

    @AfterEach void clearSession() { SessionManager.clear(); }

    @Test void registrationCreatesPatientAndMedicalFileInOneCommittedTransaction() {
        var result = service.register(validRequest(LocalDate.now().minusYears(32)));

        assertEquals(1L, result.id());
        assertEquals(1, patients.insertCount);
        assertEquals(1, dossiers.insertCount);
        assertTrue(transactionState.committed);
        assertFalse(transactionState.rolledBack);
        assertEquals("INCONNU", patients.lastInserted.groupeSanguin());
    }

    @Test void doctorRoleInMultiRoleSessionIsRecordedAsDossierCreator() {
        SessionManager.setSession(new UserPrincipal(41L, "Nora Martin", "nora@example.test", "nora",
                RoleType.SECRETAIRE, Sexe.Femme, List.of("PATIENT_CREATE"), null, LocalDateTime.now(),
                List.of(RoleType.SECRETAIRE, RoleType.MEDECIN)));

        service.register(validRequest(LocalDate.now().minusYears(30)));

        assertEquals(41L, dossiers.lastDoctorId);
    }

    @Test void dossierCreationFailureRollsBackPatientRegistration() {
        dossiers.failOnInsert = true;

        assertThrows(ServiceException.class, () -> service.register(validRequest(LocalDate.now().minusYears(18))));

        assertEquals(1, patients.insertCount);
        assertEquals(1, dossiers.insertCount);
        assertTrue(transactionState.rolledBack);
        assertFalse(transactionState.committed);
    }

    @Test void futureBirthDateIsRejectedBeforeOpeningTransaction() {
        assertThrows(ServiceException.class, () -> service.register(validRequest(LocalDate.now().plusDays(1))));

        assertEquals(0, patients.insertCount);
        assertFalse(transactionState.transactionStarted);
    }

    @Test void invalidEmailIsRejectedBeforeOpeningTransaction() {
        var request = new PatientCreateRequest("Martin", "Nora", LocalDate.now().minusYears(25), Sexe.Femme,
                null, null, null, "adresse-invalide", null, null, null, null, null, null);

        assertThrows(ServiceException.class, () -> service.register(request));

        assertFalse(transactionState.transactionStarted);
    }

    @Test void overlongCinIsRejectedBeforeOpeningTransaction() {
        var request = new PatientCreateRequest("Martin", "Nora", LocalDate.now().minusYears(25), Sexe.Femme,
                "C".repeat(31), null, null, null, null, null, null, null, null, null);

        assertThrows(ServiceException.class, () -> service.register(request));

        assertFalse(transactionState.transactionStarted);
    }

    @Test void administrativeDetailsDoNotExposeBloodGroup() {
        var details = service.findById(1L);

        assertNotNull(details);
        assertFalse(List.of(details.getClass().getRecordComponents()).stream()
                .anyMatch(component -> component.getName().equalsIgnoreCase("groupeSanguin")));
    }

    @Test void administrativeUpdatePreservesClinicalBloodGroup() {
        service.update(1L, new PatientUpdateRequest("Martin", "Nora", LocalDate.now().minusYears(31),
                Sexe.Femme, null, null, null, null, null, null, null, null, null, null));

        assertEquals("AB_POSITIF", patients.lastInserted.groupeSanguin());
    }

    @Test void secretaryCanReadDossierReferenceWithoutClinicalData() {
        SessionManager.setSession(principal("PATIENT_READ"));

        var dossier = service.getDossier(1L);

        assertEquals("DM-TEST", dossier.numero());
        assertFalse(List.of(dossier.getClass().getRecordComponents()).stream()
                .anyMatch(component -> component.getName().toLowerCase().contains("observation")
                        || component.getName().toLowerCase().contains("antecedent")));
    }

    @Test void searchReturnsDatabaseCountAndComputedAge() {
        patients.rows = List.of(patient(1L, LocalDate.now().minusYears(25)));

        var page = service.search("nora", false, 0, 20, PatientSortField.NOM, SortDirection.ASC);

        assertEquals(1L, page.totalElements());
        assertEquals(1, page.elements().size());
        assertEquals(25, page.elements().getFirst().age());
    }

    @Test void statisticsMapDatabaseCountsAndRequirePatientReadPrivilege() {
        patients.statistics = new PatientStatistics(12, 15, 4, 30, 2);
        var stats = service.statistics();
        assertEquals(12, stats.men());
        assertEquals(15, stats.women());
        assertEquals(4, stats.children());
        assertEquals(30, stats.total());
        assertEquals(2, stats.addedToday());

        SessionManager.setSession(principal("CLINICAL_READ"));
        assertThrows(ServiceException.class, service::statistics);
    }

    @Test void medicalHistoryIsReturnedOnlyToClinicalReaders() {
        var item = new ma.dentalsoft.domain.patient.PatientMedicalHistoryItem(LocalDateTime.now(), "CONSULTATION", "Consultation #1", "Observation", "VALIDEE");
        dossiers.history = List.of(item);
        var medicalFiles = new DossierMedicalServiceImpl(dossiers, patients);

        SessionManager.setSession(principal("PATIENT_READ"));
        assertThrows(ServiceException.class, () -> medicalFiles.medicalHistory(1L));

        SessionManager.setSession(principal("CLINICAL_READ"));
        assertEquals("Observation", medicalFiles.medicalHistory(1L).getFirst().details());
    }

    @Test void clinicalDataRequiresClinicalPrivilegesAndCanBeUpdatedByDoctor() {
        var clinicalService = new DossierMedicalServiceImpl(dossiers, patients);
        SessionManager.setSession(principal("PATIENT_READ"));
        assertThrows(ServiceException.class, () -> clinicalService.clinicalData(1L));

        SessionManager.setSession(principal("CLINICAL_READ", "CLINICAL_WRITE"));
        assertEquals("AB_POSITIF", clinicalService.clinicalData(1L).groupeSanguin());
        var updated = clinicalService.updateClinicalData(1L, new PatientClinicalDataUpdateRequest("o_negatif"));
        assertEquals("O_NEGATIF", updated.groupeSanguin());
        assertEquals("O_NEGATIF", patients.updatedBloodGroup);
    }

    @Test void invalidClinicalBloodGroupIsRejected() {
        SessionManager.setSession(principal("CLINICAL_READ", "CLINICAL_WRITE"));
        var clinicalService = new DossierMedicalServiceImpl(dossiers, patients);

        assertThrows(ServiceException.class, () -> clinicalService.updateClinicalData(1L, new PatientClinicalDataUpdateRequest("NOT_A_BLOOD_GROUP")));
        assertEquals(0, patients.bloodGroupUpdateCount);
    }

    private static PatientCreateRequest validRequest(LocalDate birthDate) {
        return new PatientCreateRequest("Martin", "Nora", birthDate, Sexe.Femme,
                null, null, null, null, null, null, null, null, null, null);
    }

    private static UserPrincipal principal(String... privileges) {
        return new UserPrincipal(41L, "Nora Martin", "nora@example.test", "nora",
                RoleType.SECRETAIRE, Sexe.Femme, List.of(privileges), null, LocalDateTime.now(),
                List.of(RoleType.SECRETAIRE));
    }

    private static Patient patient(long id, LocalDate birthDate) {
        return new Patient(id, "Martin", "Nora", birthDate, Sexe.Femme,
                null, null, null, null, null, null, "AB_POSITIF", null, null,
                null, null, false, LocalDateTime.now());
    }

    private static java.sql.Connection connection(TransactionState state) {
        return (java.sql.Connection) Proxy.newProxyInstance(
                java.sql.Connection.class.getClassLoader(), new Class<?>[]{java.sql.Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getAutoCommit" -> state.autoCommit;
                    case "setAutoCommit" -> { state.autoCommit = (boolean) args[0]; if (!state.autoCommit) state.transactionStarted = true; yield null; }
                    case "commit" -> { state.committed = true; yield null; }
                    case "rollback" -> { state.rolledBack = true; yield null; }
                    case "toString" -> "PatientServiceTestConnection";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static final class TransactionState {
        boolean autoCommit = true;
        boolean transactionStarted;
        boolean committed;
        boolean rolledBack;
    }

    private static final class FakePatientRepo implements PatientRepo {
        int insertCount;
        int bloodGroupUpdateCount;
        String updatedBloodGroup;
        Patient lastInserted;
        PatientStatistics statistics = new PatientStatistics(0, 0, 0, 0, 0);
        List<Patient> rows = List.of(patient(1L, LocalDate.now().minusYears(31)));

        @Override public Patient findById(long id) { return rows.stream().filter(p -> p.id() == id).findFirst().orElse(null); }
        @Override public Patient findByIdAndNotArchived(long id) { Patient patient = findById(id); return patient != null && !patient.archive() ? patient : null; }
        @Override public List<Patient> search(String query, boolean includeArchived, PatientSortField sort, SortDirection direction, int offset, int limit) { return rows; }
        @Override public long count(String query, boolean includeArchived) { return rows.size(); }
        @Override public PatientStatistics statistics(LocalDate today) { return statistics; }
        @Override public Patient insert(Patient patient) {
            insertCount++;
            lastInserted = new Patient(1L, patient.nom(), patient.prenom(), patient.dateNaissance(), patient.sexe(),
                    patient.cin(), patient.passeport(), patient.telephone(), patient.email(), patient.adresse(),
                    patient.profession(), patient.groupeSanguin(), patient.mutuelle(), patient.numeroAssurance(),
                    patient.contactUrgenceNom(), patient.contactUrgenceTelephone(), false, LocalDateTime.now());
            return lastInserted;
        }
        @Override public boolean update(Patient patient) { lastInserted = patient; return true; }
        @Override public boolean updateBloodGroup(long patientId, String bloodGroup) { bloodGroupUpdateCount++; updatedBloodGroup = bloodGroup; return true; }
        @Override public boolean setArchived(long id, boolean archived) { return true; }
    }

    private static final class FakeDossierRepo implements DossierMedicalRepo {
        int insertCount;
        boolean failOnInsert;
        Long lastDoctorId;
        List<ma.dentalsoft.domain.patient.PatientMedicalHistoryItem> history = List.of();

        @Override public DossierMedical findByPatientId(long patientId) {
            return new DossierMedical(1L, "DM-TEST", patientId, null, LocalDateTime.now(), LocalDateTime.now());
        }
        @Override public DossierMedical insert(long patientId, Long doctorId) {
            insertCount++;
            lastDoctorId = doctorId;
            if (failOnInsert) throw new IllegalStateException("simulated dossier insert failure");
            return findByPatientId(patientId);
        }
        @Override public List<ma.dentalsoft.domain.patient.PatientMedicalHistoryItem> findHistoryByDossierId(long dossierId) { return history; }
    }
}
