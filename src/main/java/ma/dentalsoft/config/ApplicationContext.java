
//had fichier prepare les composont et cree leur relation
package ma.dentalsoft.config;

import ma.dentalsoft.service.billing.api.GestionFacturation;
import ma.dentalsoft.service.billing.api.SituationPatientService;
import ma.dentalsoft.service.billing.api.PaiementService;
import ma.dentalsoft.service.billing.impl.GestionFacturationJdbc;
import ma.dentalsoft.repository.api.security.RoleRepo;
import ma.dentalsoft.repository.api.security.UserRepo;
import ma.dentalsoft.repository.api.agenda.RdvRepo;
import ma.dentalsoft.repository.api.agenda.IndisponibiliteRepo;
import ma.dentalsoft.repository.mySql.agenda.RdvRepoImpl;
import ma.dentalsoft.repository.mySql.agenda.IndisponibiliteRepoImpl;
import ma.dentalsoft.service.agenda.api.AgendaService;
import ma.dentalsoft.service.agenda.impl.AgendaServiceImpl;
import ma.dentalsoft.repository.api.patient.PatientRepo;
import ma.dentalsoft.repository.api.patient.DossierMedicalRepo;
import ma.dentalsoft.repository.api.patient.AntecedentRepo;
import ma.dentalsoft.repository.mySql.patient.PatientRepoImpl;
import ma.dentalsoft.repository.mySql.patient.DossierMedicalRepoImpl;
import ma.dentalsoft.repository.mySql.patient.AntecedentRepoImpl;
import ma.dentalsoft.service.patient.api.PatientService;
import ma.dentalsoft.service.patient.api.PatientRegistrationService;
import ma.dentalsoft.service.patient.api.AntecedentService;
import ma.dentalsoft.service.patient.api.DossierMedicalService;
import ma.dentalsoft.service.patient.impl.PatientServiceImpl;
import ma.dentalsoft.service.patient.impl.AntecedentServiceImpl;
import ma.dentalsoft.service.patient.impl.DossierMedicalServiceImpl;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;
import ma.dentalsoft.ui.modules.patient.controller.impl.PatientControllerImpl;
import ma.dentalsoft.repository.api.cabinet.CabinetRepo;
import ma.dentalsoft.repository.api.finance.ChargeRepo;
import ma.dentalsoft.repository.api.finance.FinancialReportRepo;
import ma.dentalsoft.repository.mySql.cabinet.CabinetRepoImpl;
import ma.dentalsoft.repository.mySql.finance.ChargeRepoImpl;
import ma.dentalsoft.repository.mySql.finance.FinancialReportRepoImpl;
import ma.dentalsoft.service.cabinet.api.CabinetService;
import ma.dentalsoft.service.cabinet.impl.CabinetServiceImpl;
import ma.dentalsoft.service.finance.api.ChargeService;
import ma.dentalsoft.service.finance.api.FinancialReportService;
import ma.dentalsoft.service.finance.impl.ChargeServiceImpl;
import ma.dentalsoft.service.finance.impl.FinancialReportServiceImpl;
import ma.dentalsoft.service.security.admin.api.UserAdministrationService;
import ma.dentalsoft.service.security.admin.api.RoleAdministrationService;
import ma.dentalsoft.service.security.admin.impl.UserAdministrationServiceImpl;
import ma.dentalsoft.service.security.admin.impl.RoleAdministrationServiceImpl;
import ma.dentalsoft.service.security.authorization.api.AuthorizationService;
import ma.dentalsoft.service.security.authorization.impl.AuthorizationServiceImpl;
import ma.dentalsoft.service.security.authentication.api.AuthService;
import ma.dentalsoft.service.security.authentication.api.LoginFormValidator;
import ma.dentalsoft.service.security.authentication.api.PasswordEncoder;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import ma.dentalsoft.ui.modules.authentication.controller.api.LoginController;
import ma.dentalsoft.ui.modules.agenda.controller.api.AgendaController;
import ma.dentalsoft.ui.modules.agenda.controller.impl.AgendaControllerImpl;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class ApplicationContext {
    private static final ApplicationContext INSTANCE = new ApplicationContext();
    private final Map<Class<?>, Object> beans = new HashMap<>();
    private Connection connection;
    private String initializationError;

    private ApplicationContext() {
        try {
            Properties props = new Properties();
            try (InputStream in = openConfiguration()) {
                if (in != null) props.load(in);
            }

            connection = JdbcConnectionFactory.createConnection(props);
            beans.put(Connection.class, connection);

            var txManager = new JdbcTransactionManager(connection);
            beans.put(JdbcTransactionManager.class, txManager);

            RdvRepo rdvRepo = new RdvRepoImpl(connection);
            IndisponibiliteRepo indisponibiliteRepo = new IndisponibiliteRepoImpl(connection);
            AgendaService agendaService = new AgendaServiceImpl(rdvRepo, indisponibiliteRepo, txManager);
            beans.put(RdvRepo.class, rdvRepo);
            beans.put(IndisponibiliteRepo.class, indisponibiliteRepo);
            beans.put(AgendaService.class, agendaService);
            beans.put(AgendaController.class, new AgendaControllerImpl(agendaService));

            PatientRepo patientRepo = new PatientRepoImpl(connection);
            DossierMedicalRepo dossierRepo = new DossierMedicalRepoImpl(connection);
            AntecedentRepo antecedentRepo = new AntecedentRepoImpl(connection);
            PatientServiceImpl patientService = new PatientServiceImpl(patientRepo, dossierRepo, txManager);
            AntecedentService antecedentService = new AntecedentServiceImpl(antecedentRepo, dossierRepo, patientRepo, txManager);
            DossierMedicalService dossierService = new DossierMedicalServiceImpl(dossierRepo, patientRepo);
            PatientController patientController = new PatientControllerImpl(patientService, patientService, antecedentService, dossierService);
            beans.put(PatientRepo.class, patientRepo);
            beans.put(DossierMedicalRepo.class, dossierRepo);
            beans.put(AntecedentRepo.class, antecedentRepo);
            beans.put(PatientService.class, patientService);
            beans.put(PatientRegistrationService.class, patientService);
            beans.put(AntecedentService.class, antecedentService);
            beans.put(DossierMedicalService.class, dossierService);
            beans.put(PatientController.class, patientController);

            var userRepoClass = Class.forName(required(props, "dao.userDao"));
            var roleRepoClass = Class.forName(required(props, "dao.roleDao"));
            UserRepo userRepo = (UserRepo) userRepoClass.getDeclaredConstructor(Connection.class).newInstance(connection);
            RoleRepo roleRepo = (RoleRepo) roleRepoClass.getDeclaredConstructor(Connection.class).newInstance(connection);
            beans.put(UserRepo.class, userRepo);
            beans.put(RoleRepo.class, roleRepo);

            AuthorizationService authorization = new AuthorizationServiceImpl(userRepo, roleRepo);
            beans.put(AuthorizationService.class, authorization);

            var cabinetRepo = new CabinetRepoImpl(connection);
            var chargeRepo = new ChargeRepoImpl(connection);
            var reportRepo = new FinancialReportRepoImpl(connection);
            beans.put(RoleAdministrationService.class, new RoleAdministrationServiceImpl(roleRepo, txManager, authorization));
            beans.put(CabinetRepo.class, cabinetRepo);
            beans.put(CabinetService.class, new CabinetServiceImpl(cabinetRepo, authorization));
            beans.put(ChargeRepo.class, chargeRepo);
            beans.put(ChargeService.class, new ChargeServiceImpl(chargeRepo, authorization));
            beans.put(FinancialReportRepo.class, reportRepo);


            var validatorClass = Class.forName(required(props, "service.loginFormValidator"));
            var encoderClass = Class.forName(required(props, "service.passwordEncoder"));
            LoginFormValidator validator = (LoginFormValidator) validatorClass.getDeclaredConstructor().newInstance();
            PasswordEncoder encoder = (PasswordEncoder) encoderClass.getDeclaredConstructor().newInstance();
            beans.put(LoginFormValidator.class, validator);
            beans.put(PasswordEncoder.class, encoder);

            UserAdministrationService userAdministration = new UserAdministrationServiceImpl(
                    userRepo, roleRepo, encoder, txManager, authorization);
            beans.put(UserAdministrationService.class, userAdministration);

            var authServiceClass = Class.forName(required(props, "service.authService"));
            AuthService authService = (AuthService) authServiceClass
                    .getDeclaredConstructor(UserRepo.class, RoleRepo.class, LoginFormValidator.class, PasswordEncoder.class)
                    .newInstance(userRepo, roleRepo, validator, encoder);
            beans.put(AuthService.class, authService);
            beans.put(GestionFacturation.class,
                    new GestionFacturationJdbc(connection, txManager, authService::getCurrentPrincipal));
            beans.put(SituationPatientService.class, beans.get(GestionFacturation.class));
            beans.put(PaiementService.class, beans.get(GestionFacturation.class));
            beans.put(FinancialReportService.class, new FinancialReportServiceImpl(reportRepo, authorization,
                    getBean(PaiementService.class)));

            var loginControllerClass = Class.forName(required(props, "controller.loginController"));
            LoginController loginController = (LoginController) loginControllerClass
                    .getDeclaredConstructor(AuthService.class)
                    .newInstance(authService);
            beans.put(LoginController.class, loginController);

            Runtime.getRuntime().addShutdownHook(new Thread(this::closeConnection));
        } catch (Exception e) {
            initializationError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            closeConnection();
        }
    }

    public static ApplicationContext getInstance() { return INSTANCE; }
    public <T> T getBean(Class<T> clazz) { return clazz.cast(beans.get(clazz)); }
    public boolean isReady() { return initializationError == null && connection != null && beans.containsKey(LoginController.class) && beans.containsKey(PatientController.class) && beans.containsKey(AgendaController.class); }

    public String getInitializationError() {
        if (initializationError != null && !initializationError.isBlank()) return initializationError;
        if (connection == null) return "Impossible d'établir la connexion à la base de données MySQL.";
        if (!beans.containsKey(LoginController.class)) return "Le contrôleur d'authentification n'a pas pu être initialisé.";
        return "Erreur d'initialisation inconnue.";
    }

    private String required(Properties props, String key) {
        String val = props.getProperty(key);
        if (val == null || val.isBlank()) throw new IllegalStateException("Propriété manquante : " + key);
        return val.trim();
    }

    private InputStream openConfiguration() throws Exception {
        Path p = Path.of("application.properties");
        if (Files.isRegularFile(p)) return Files.newInputStream(p);
        p = Path.of("src/main/resources/application.properties");
        if (Files.isRegularFile(p)) return Files.newInputStream(p);
        return getClass().getClassLoader().getResourceAsStream("application.properties");
    }

    private void closeConnection() {
        if (connection != null) {
            try { if (!connection.isClosed()) connection.close(); } catch (SQLException ignored) {}
        }
    }
}
