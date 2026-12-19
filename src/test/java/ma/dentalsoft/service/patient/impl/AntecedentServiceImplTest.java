package ma.dentalsoft.service.patient.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.enums.Sexe;
import ma.dentalsoft.domain.patient.Antecedent;
import ma.dentalsoft.domain.patient.DossierAntecedent;
import ma.dentalsoft.domain.patient.DossierMedical;
import ma.dentalsoft.domain.patient.Patient;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.repository.api.patient.AntecedentRepo;
import ma.dentalsoft.repository.api.patient.DossierMedicalRepo;
import ma.dentalsoft.repository.api.patient.PatientRepo;
import ma.dentalsoft.dto.patient.request.PatientSortField;
import ma.dentalsoft.dto.patient.request.SortDirection;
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

class AntecedentServiceImplTest {
    private SessionState sessionState;
    private FakeAntecedentRepo antecedents;
    private FakePatientRepo patients;
    private FakeDossierRepo dossiers;
    private AntecedentServiceImpl service;

    @BeforeEach void setUp() {
        setPrivileges("CLINICAL_READ", "CLINICAL_WRITE");
        sessionState = new SessionState();
        antecedents = new FakeAntecedentRepo();
        patients = new FakePatientRepo();
        dossiers = new FakeDossierRepo();
        service = new AntecedentServiceImpl(antecedents, dossiers, patients,
                new JdbcTransactionManager(connection(sessionState)));
    }

    @AfterEach void clearSession() { SessionManager.clear(); }

    @Test void associationNormalizesRiskAndCommentInsideTransaction() {
        service.associate(7L, 4L, " moyenne ", "  Allergie déclarée  ");

        assertEquals(7L, antecedents.savedAssociation.dossierId());
        assertEquals(4L, antecedents.savedAssociation.antecedentId());
        assertEquals("MOYENNE", antecedents.savedAssociation.niveauRisque());
        assertEquals("Allergie déclarée", antecedents.savedAssociation.commentaire());
        assertTrue(antecedents.savedAssociation.actif());
        assertTrue(sessionState.committed);
        assertFalse(sessionState.rolledBack);
    }

    @Test void associationRequiresClinicalWritePrivilege() {
        setPrivileges("CLINICAL_READ");

        assertThrows(ServiceException.class, () -> service.associate(7L, 4L, "FAIBLE", null));

        assertFalse(sessionState.transactionStarted);
        assertNull(antecedents.savedAssociation);
    }

    @Test void inactiveCatalogItemIsRejectedAndTransactionRolledBack() {
        antecedents.catalogItemActive = false;

        assertThrows(ServiceException.class, () -> service.associate(7L, 4L, "FAIBLE", null));

        assertTrue(sessionState.rolledBack);
        assertNull(antecedents.savedAssociation);
    }

    @Test void archivedPatientCannotReceiveNewAssociation() {
        patients.patientActive = false;

        assertThrows(ServiceException.class, () -> service.associate(7L, 4L, "FAIBLE", null));

        assertTrue(sessionState.rolledBack);
        assertNull(antecedents.savedAssociation);
        assertFalse(antecedents.catalogCheckCalled);
    }

    @Test void associationAndCatalogItemsAreDeactivatedWithoutDeletion() {
        service.deactivateAssociation(7L, 4L);
        service.deactivateCatalogItem(4L);

        assertEquals(Boolean.FALSE, antecedents.associationActiveValue);
        assertEquals(Boolean.FALSE, antecedents.catalogActiveValue);
    }

    @Test void doctorCanCreateValidatedCatalogEntry() {
        var created = service.createCatalogItem(new ma.dentalsoft.dto.patient.request.AntecedentCatalogRequest(
                " asthma ", " maladie_chronique ", " Asthme ", "Suivi respiratoire", " critique "));

        assertEquals("ASTHMA", created.code());
        assertEquals("MALADIE_CHRONIQUE", created.type());
        assertEquals("Asthme", created.libelle());
        assertEquals("CRITIQUE", created.priorite());
        assertTrue(created.actif());
    }

    @Test void invalidCatalogEntryIsRejectedBeforePersistence() {
        assertThrows(ServiceException.class, () -> service.createCatalogItem(
                new ma.dentalsoft.dto.patient.request.AntecedentCatalogRequest("bad code", "AUTRE", "Test", null, "FAIBLE")));
        assertNull(antecedents.savedCatalogItem);
    }

    @Test void doctorCanUpdateCatalogEntryAndReactivateIt() {
        service.updateCatalogItem(4L, new ma.dentalsoft.dto.patient.request.AntecedentCatalogRequest(
                "asthma_v2", "AUTRE", "Asthme suivi", null, "ELEVEE"));
        service.setCatalogItemActive(4L, true);

        assertEquals("ASTHMA_V2", antecedents.savedCatalogItem.code());
        assertEquals(Boolean.TRUE, antecedents.catalogActiveValue);
    }

    @Test void historyReadRequiresClinicalReadPrivilege() {
        setPrivileges("CLINICAL_WRITE");

        assertThrows(ServiceException.class, () -> service.forPatient(7L, true));
        assertEquals(0, antecedents.historyReadCount);
    }

    private static void setPrivileges(String... privileges) {
        SessionManager.setSession(new UserPrincipal(12L, "Médecin Test", "medecin@example.test", "medecin",
                RoleType.MEDECIN, Sexe.Femme, List.of(privileges), null, LocalDateTime.now(),
                List.of(RoleType.MEDECIN)));
    }

    private static java.sql.Connection connection(SessionState state) {
        return (java.sql.Connection) Proxy.newProxyInstance(
                java.sql.Connection.class.getClassLoader(), new Class<?>[]{java.sql.Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getAutoCommit" -> state.autoCommit;
                    case "setAutoCommit" -> { state.autoCommit = (boolean) args[0]; if (!state.autoCommit) state.transactionStarted = true; yield null; }
                    case "commit" -> { state.committed = true; yield null; }
                    case "rollback" -> { state.rolledBack = true; yield null; }
                    case "toString" -> "AntecedentServiceTestConnection";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static final class SessionState {
        boolean autoCommit = true;
        boolean transactionStarted;
        boolean committed;
        boolean rolledBack;
    }

    private static final class FakeAntecedentRepo implements AntecedentRepo {
        boolean catalogItemActive = true;
        boolean catalogCheckCalled;
        int historyReadCount;
        DossierAntecedent savedAssociation;
        Antecedent savedCatalogItem;
        Boolean associationActiveValue;
        Boolean catalogActiveValue;

        @Override public List<Antecedent> findActiveCatalog() { return List.of(); }
        @Override public List<Antecedent> findCatalogIncludingInactive() { return List.of(new Antecedent(4L,"ASTHMA","MALADIE_CHRONIQUE","Asthme",null,"MOYENNE",true)); }
        @Override public Antecedent saveCatalog(Antecedent item) { savedCatalogItem = item; return new Antecedent(4L,item.code(),item.type(),item.libelle(),item.description(),item.priorite(),item.actif()); }
        @Override public boolean isActiveCatalogItem(long antecedentId) { catalogCheckCalled = true; return catalogItemActive; }
        @Override public List<DossierAntecedent> findForDossier(long dossierId, boolean includeInactive) { historyReadCount++; return List.of(); }
        @Override public void associate(DossierAntecedent association) { savedAssociation = association; }
        @Override public boolean setAssociationActive(long dossierId, long antecedentId, boolean active) { associationActiveValue = active; return true; }
        @Override public boolean setCatalogActive(long antecedentId, boolean active) { catalogActiveValue = active; return true; }
    }

    private static final class FakePatientRepo implements PatientRepo {
        boolean patientActive = true;
        private Patient patient() {
            return patientActive ? new Patient(7L, "Martin", "Nora", LocalDate.of(1990, 1, 1), Sexe.Femme,
                    null, null, null, null, null, null, "INCONNU", null, null, null, null, false, LocalDateTime.now()) : null;
        }
        @Override public Patient findById(long id) { return patient(); }
        @Override public Patient findByIdAndNotArchived(long id) { return patient(); }
        @Override public List<Patient> search(String query, boolean includeArchived, PatientSortField sort, SortDirection direction, int offset, int limit) { return List.of(); }
        @Override public long count(String query, boolean includeArchived) { return 0; }
        @Override public ma.dentalsoft.domain.patient.PatientStatistics statistics(LocalDate today) { return new ma.dentalsoft.domain.patient.PatientStatistics(0,0,0,0,0); }
        @Override public Patient insert(Patient patient) { throw new UnsupportedOperationException(); }
        @Override public boolean update(Patient patient) { throw new UnsupportedOperationException(); }
        @Override public boolean updateBloodGroup(long patientId, String bloodGroup) { throw new UnsupportedOperationException(); }
        @Override public boolean setArchived(long id, boolean archived) { throw new UnsupportedOperationException(); }
    }

    private static final class FakeDossierRepo implements DossierMedicalRepo {
        @Override public DossierMedical findByPatientId(long patientId) {
            return new DossierMedical(7L, "DM-TEST", patientId, 12L, LocalDateTime.now(), LocalDateTime.now());
        }
        @Override public DossierMedical insert(long patientId, Long doctorId) { throw new UnsupportedOperationException(); }
    }
}
