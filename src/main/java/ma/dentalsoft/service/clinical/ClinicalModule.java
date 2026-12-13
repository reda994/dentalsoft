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
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;

import java.sql.Connection;

/** Construit les services M4 à partir de la connexion partagée fournie par l'application. */
public final class ClinicalModule {
    private final ActeService acteService;
    private final ConsultationService consultationService;
    private final InterventionService interventionService;

    public ClinicalModule(Connection connection) {
        if (connection == null) throw new IllegalArgumentException("La connexion JDBC est obligatoire");
        var acteRepo = new ActeRepoImpl(connection);
        var consultationRepo = new ConsultationRepoImpl(connection);
        var interventionRepo = new InterventionRepoImpl(connection);
        var transactionManager = new JdbcTransactionManager(connection);

        acteService = new ActeServiceImpl(acteRepo);
        consultationService = new ConsultationServiceImpl(consultationRepo);
        interventionService = new InterventionServiceImpl(
                interventionRepo, consultationRepo, acteRepo, transactionManager);
    }

    public ActeService actes() { return acteService; }
    public ConsultationService consultations() { return consultationService; }
    public InterventionService interventions() { return interventionService; }
}
