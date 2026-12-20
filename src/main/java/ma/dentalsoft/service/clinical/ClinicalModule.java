package ma.dentalsoft.service.clinical;

import ma.dentalsoft.repository.mySql.clinical.ActeRepoImpl;
import ma.dentalsoft.repository.mySql.clinical.ConsultationRepoImpl;
import ma.dentalsoft.repository.mySql.clinical.InterventionRepoImpl;
import ma.dentalsoft.service.clinical.api.ActeService;
import ma.dentalsoft.service.clinical.api.ConsultationService;
import ma.dentalsoft.service.clinical.api.InterventionService;
import ma.dentalsoft.service.clinical.impl.ActeServiceImpl;
import ma.dentalsoft.service.clinical.impl.ConsultationServiceImpl;
import ma.dentalsoft.service.clinical.impl.InterventionServiceImpl;
import ma.dentalsoft.service.clinical.impl.ValidatedConsultationLookup;
import ma.dentalsoft.service.patient.api.PatientService;
import ma.dentalsoft.service.ordonnances.api.ConsultationLookup;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import ma.dentalsoft.service.agenda.api.AgendaService;

import java.sql.Connection;

/** Construit les services M4 à partir de la connexion partagée fournie par l'application. */
public final class ClinicalModule {
    private final ActeService acteService;
    private final ConsultationService consultationService;
    private final InterventionService interventionService;
    private final ConsultationLookup consultationLookup;

    public ClinicalModule(Connection connection, PatientService patientService,
                          AgendaService agendaService, JdbcTransactionManager transactionManager) {
        if (connection == null) throw new IllegalArgumentException("La connexion JDBC est obligatoire");
        if (patientService == null || agendaService == null || transactionManager == null)
            throw new IllegalArgumentException("Les services partagés M2/M3 et le gestionnaire de transaction sont obligatoires");
        var acteRepo = new ActeRepoImpl(connection);
        var consultationRepo = new ConsultationRepoImpl(connection);
        var interventionRepo = new InterventionRepoImpl(connection);

        acteService = new ActeServiceImpl(acteRepo);
        consultationService = new ConsultationServiceImpl(consultationRepo, patientService, transactionManager, agendaService);
        consultationLookup = new ValidatedConsultationLookup(consultationService);
        interventionService = new InterventionServiceImpl(
                interventionRepo, consultationRepo, acteRepo, transactionManager);
    }

    public ActeService actes() { return acteService; }
    public ConsultationService consultations() { return consultationService; }
    public InterventionService interventions() { return interventionService; }
    public ConsultationLookup consultationLookup() { return consultationLookup; }
}
