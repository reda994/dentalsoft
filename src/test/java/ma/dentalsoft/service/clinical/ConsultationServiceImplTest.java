package ma.dentalsoft.service.clinical;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.clinical.Consultation;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.patient.Patient;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.repository.api.clinical.ConsultationRepo;
import ma.dentalsoft.service.clinical.impl.ConsultationServiceImpl;
import ma.dentalsoft.service.patient.api.PatientService;
import ma.dentalsoft.service.shared.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConsultationServiceImplTest {
    private static final Long DOCTOR_ID = 7L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 13, 10, 0);

    @AfterEach
    void clearSession() {
        SessionManager.clear();
    }

    @Test
    void createUsesSignedInDoctorAndStartsAsDraftForActivePatient() {
        setDoctorSession();
        AtomicReference<Consultation> saved = new AtomicReference<>();
        AtomicInteger patientChecks = new AtomicInteger();
        ConsultationRepo repo = repository(saved, new AtomicReference<>(), new AtomicInteger());
        PatientService patients = patients(false, patientChecks);
        ConsultationServiceImpl service = service(repo, patients, new AtomicInteger());

        ConsultationDTO result = service.create(new ConsultationDTO(null, 10L, 999L, null,
                NOW, "Diagnostic initial", "VALIDEE"));

        assertEquals(99L, result.idConsultation());
        assertEquals(DOCTOR_ID, result.idMedecin());
        assertEquals("BROUILLON", result.statut());
        assertEquals(1, patientChecks.get());
        assertEquals(DOCTOR_ID, saved.get().getIdMedecin());
    }

    @Test
    void createRejectsArchivedPatientAndRollsBackWithoutSaving() {
        setDoctorSession();
        AtomicReference<Consultation> saved = new AtomicReference<>();
        AtomicInteger patientChecks = new AtomicInteger();
        AtomicInteger rollbacks = new AtomicInteger();
        ConsultationServiceImpl service = service(
                repository(saved, new AtomicReference<>(), new AtomicInteger()),
                patients(true, patientChecks), rollbacks);

        assertThrows(ServiceException.class, () -> service.create(
                new ConsultationDTO(null, 10L, null, null, NOW, "Observation", null)));

        assertEquals(1, patientChecks.get());
        assertEquals(null, saved.get());
        assertEquals(1, rollbacks.get());
    }

    @Test
    void validatedConsultationCannotBeEdited() {
        setDoctorSession();
        AtomicInteger updates = new AtomicInteger();
        Consultation validated = new Consultation(55L, 10L, DOCTOR_ID, null, NOW, "Validée", "VALIDEE");
        AtomicReference<Consultation> existing = new AtomicReference<>(validated);
        ConsultationRepo repo = repository(new AtomicReference<>(), existing, updates);
        ConsultationServiceImpl service = service(repo, patients(false, new AtomicInteger()), new AtomicInteger());

        assertThrows(ServiceException.class, () -> service.update(
                new ConsultationDTO(55L, 10L, DOCTOR_ID, null, NOW, "Modification interdite", "BROUILLON")));

        assertEquals(0, updates.get());
    }

    private static ConsultationServiceImpl service(ConsultationRepo repo, PatientService patients,
                                                    AtomicInteger rollbacks) {
        return new ConsultationServiceImpl(repo, patients, new JdbcTransactionManager(connection(rollbacks)));
    }

    private static ConsultationRepo repository(AtomicReference<Consultation> saved,
                                               AtomicReference<Consultation> existing,
                                               AtomicInteger updates) {
        return (ConsultationRepo) Proxy.newProxyInstance(ConsultationRepo.class.getClassLoader(),
                new Class<?>[]{ConsultationRepo.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "save" -> {
                        Consultation consultation = (Consultation) args[0];
                        consultation.setIdConsultation(99L);
                        consultation.setStatut("BROUILLON");
                        saved.set(consultation);
                        yield consultation;
                    }
                    case "findPatientIdByDossierId" -> Optional.of(44L);
                    case "findById" -> Optional.ofNullable(existing.get());
                    case "update" -> { updates.incrementAndGet(); yield true; }
                    case "findAll", "findValidated" -> List.of();
                    case "validateById" -> true;
                    case "toString" -> "ConsultationRepoTestDouble";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static PatientService patients(boolean archived, AtomicInteger checks) {
        Patient patient = new Patient(44L, "Patient", "Test", null, null, null, null,
                null, null, null, null, "INCONNU", null, null, null, null, archived, null);
        return (PatientService) Proxy.newProxyInstance(PatientService.class.getClassLoader(),
                new Class<?>[]{PatientService.class}, (proxy, method, args) -> {
                    if (method.getName().equals("findNonArchivedById")) {
                        checks.incrementAndGet();
                        if (archived) throw new ServiceException("Patient introuvable ou archivé");
                        return patient;
                    }
                    if (method.getName().equals("toString")) return "PatientServiceTestDouble";
                    throw new UnsupportedOperationException(method.getName());
                });
    }

    private static Connection connection(AtomicInteger rollbacks) {
        AtomicBoolean autoCommit = new AtomicBoolean(true);
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getAutoCommit" -> autoCommit.get();
                    case "setAutoCommit" -> { autoCommit.set((boolean) args[0]); yield null; }
                    case "commit" -> null;
                    case "rollback" -> { rollbacks.incrementAndGet(); yield null; }
                    case "toString" -> "ConnectionTestDouble";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static void setDoctorSession() {
        SessionManager.setSession(new UserPrincipal(DOCTOR_ID, "Docteur Test", "test@example.ma", "docteur.test",
                RoleType.MEDECIN, null, List.of("CLINICAL_READ", "CLINICAL_WRITE", "PATIENT_READ"), null, null,
                List.of(RoleType.MEDECIN)));
    }
}
