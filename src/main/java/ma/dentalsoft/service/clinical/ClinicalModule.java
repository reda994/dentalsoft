package ma.dentalsoft.service.clinical;

import ma.dentalsoft.repository.mySql.clinical.ActeRepoImpl;
import ma.dentalsoft.repository.mySql.clinical.ConsultationRepoImpl;
import ma.dentalsoft.repository.mySql.clinical.InterventionRepoImpl;
import ma.dentalsoft.repository.mySql.patient.DossierMedicalRepoImpl;
import ma.dentalsoft.repository.mySql.patient.PatientRepoImpl;
import ma.dentalsoft.repository.mySql.agenda.RdvRepoImpl;
import ma.dentalsoft.repository.mySql.agenda.IndisponibiliteRepoImpl;
import ma.dentalsoft.service.agenda.impl.AgendaServiceImpl;
import ma.dentalsoft.service.clinical.api.ActeService;
import ma.dentalsoft.service.clinical.api.ConsultationService;
import ma.dentalsoft.service.clinical.api.InterventionService;
import ma.dentalsoft.service.clinical.impl.ActeServiceImpl;
import ma.dentalsoft.service.clinical.impl.ConsultationServiceImpl;
import ma.dentalsoft.service.clinical.impl.InterventionServiceImpl;
import ma.dentalsoft.service.clinical.impl.ValidatedConsultationLookup;
import ma.dentalsoft.service.patient.api.PatientService;
import ma.dentalsoft.dto.patient.request.PatientSortField;
import ma.dentalsoft.dto.patient.request.SortDirection;
import ma.dentalsoft.dto.patient.response.PatientPageDto;
import ma.dentalsoft.service.patient.impl.PatientServiceImpl;
import ma.dentalsoft.service.ordonnances.api.ConsultationLookup;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;

import java.sql.Connection;

/** Construit les services M4 à partir de la connexion partagée fournie par l'application. */
public final class ClinicalModule {
    private final ActeService acteService;
    private final ConsultationService consultationService;
    private final InterventionService interventionService;
    private final ConsultationLookup consultationLookup;
    private final PatientService patientService;

    public ClinicalModule(Connection connection) {
        this(connection, connection == null ? null : new JdbcTransactionManager(connection));
    }

    public ClinicalModule(Connection connection, JdbcTransactionManager transactionManager) {
        this(connection, transactionManager, null);
    }

    public ClinicalModule(Connection connection, JdbcTransactionManager transactionManager, PatientService sharedPatientService) {
        if (connection == null) throw new IllegalArgumentException("La connexion JDBC est obligatoire");
        if (transactionManager == null) throw new IllegalArgumentException("Le gestionnaire de transaction est obligatoire");
        var acteRepo = new ActeRepoImpl(connection);
        var consultationRepo = new ConsultationRepoImpl(connection);
        var interventionRepo = new InterventionRepoImpl(connection);
        patientService = sharedPatientService != null ? sharedPatientService : new PatientServiceImpl(
                new PatientRepoImpl(connection), new DossierMedicalRepoImpl(connection), transactionManager);

        acteService = new ActeServiceImpl(acteRepo);
        var agendaService = new AgendaServiceImpl(new RdvRepoImpl(connection),
                new IndisponibiliteRepoImpl(connection), transactionManager);
        consultationService = new ConsultationServiceImpl(consultationRepo, patientService, transactionManager, agendaService);
        consultationLookup = new ValidatedConsultationLookup(consultationService);
        interventionService = new InterventionServiceImpl(
                interventionRepo, consultationRepo, acteRepo, transactionManager);
    }

    public ActeService actes() { return acteService; }
    public ConsultationService consultations() { return consultationService; }
    public InterventionService interventions() { return interventionService; }
    public ConsultationLookup consultationLookup() { return consultationLookup; }
    public PatientPageDto selectablePatients() {
        return patientService.search("", false, 0, 200, PatientSortField.NOM, SortDirection.ASC);
    }
    public Long dossierIdForPatient(long patientId) { return patientService.getDossier(patientId).id(); }
}
