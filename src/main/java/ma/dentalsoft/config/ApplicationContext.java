package ma.dentalsoft.config;

import ma.dentalsoft.service.billing.api.GestionFacturation;
import ma.dentalsoft.service.billing.impl.GestionFacturationJdbc;
import ma.dentalsoft.repository.api.security.RoleRepo;
import ma.dentalsoft.repository.api.security.UserRepo;
import ma.dentalsoft.repository.jdbc.DbMigration;
import ma.dentalsoft.service.security.authentication.api.AuthService;
import ma.dentalsoft.service.security.authentication.api.LoginFormValidator;
import ma.dentalsoft.service.security.authentication.api.PasswordEncoder;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import ma.dentalsoft.ui.modules.authentication.controller.api.LoginController;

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

            // Migration tables héritage
            DbMigration.migrate(connection);

            var txManager = new JdbcTransactionManager(connection);
            beans.put(JdbcTransactionManager.class, txManager);

            var userRepoClass = Class.forName(required(props, "dao.userDao"));
            var roleRepoClass = Class.forName(required(props, "dao.roleDao"));
            UserRepo userRepo = (UserRepo) userRepoClass.getDeclaredConstructor(Connection.class).newInstance(connection);
            RoleRepo roleRepo = (RoleRepo) roleRepoClass.getDeclaredConstructor(Connection.class).newInstance(connection);
            beans.put(UserRepo.class, userRepo);
            beans.put(RoleRepo.class, roleRepo);

            var validatorClass = Class.forName(required(props, "service.loginFormValidator"));
            var encoderClass = Class.forName(required(props, "service.passwordEncoder"));
            LoginFormValidator validator = (LoginFormValidator) validatorClass.getDeclaredConstructor().newInstance();
            PasswordEncoder encoder = (PasswordEncoder) encoderClass.getDeclaredConstructor().newInstance();
            beans.put(LoginFormValidator.class, validator);
            beans.put(PasswordEncoder.class, encoder);

            var authServiceClass = Class.forName(required(props, "service.authService"));
            AuthService authService = (AuthService) authServiceClass
                    .getDeclaredConstructor(UserRepo.class, RoleRepo.class, LoginFormValidator.class, PasswordEncoder.class)
                    .newInstance(userRepo, roleRepo, validator, encoder);
            beans.put(AuthService.class, authService);
            beans.put(GestionFacturation.class,
                    new GestionFacturationJdbc(connection, txManager, authService::getCurrentPrincipal));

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
    public boolean isReady() { return initializationError == null && connection != null && beans.containsKey(LoginController.class); }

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
