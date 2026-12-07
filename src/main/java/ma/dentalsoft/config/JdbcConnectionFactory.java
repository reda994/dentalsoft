package ma.dentalsoft.config;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class JdbcConnectionFactory {
    private static volatile Connection connection;
    private static Properties defaultProperties;

    public JdbcConnectionFactory() {}

    private static synchronized Properties getDefaultProperties() {
        if (defaultProperties == null) {
            defaultProperties = new Properties();
            try (InputStream is = JdbcConnectionFactory.class.getClassLoader()
                    .getResourceAsStream("application.properties")) {
                if (is != null) {
                    defaultProperties.load(is);
                }
            } catch (Exception ignored) {}
        }
        return defaultProperties;
    }

    /**
     * Méthode appelée par l'IoC (ApplicationContext) avec les propriétés chargées.
     */
    public static synchronized Connection createConnection(Properties properties) {
        try {
            if (connection != null && !connection.isClosed()) {
                return connection;
            }

            Properties props = (properties != null && !properties.isEmpty()) 
                    ? properties 
                    : getDefaultProperties();

            String url = props.getProperty("jdbc.url", 
                    "jdbc:mysql://localhost:3306/dentalsoft_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
            String user = props.getProperty("jdbc.user", "root");
            String pass = props.getProperty("jdbc.password", "");
            String driver = props.getProperty("jdbc.driver", "com.mysql.cj.jdbc.Driver");

            Class.forName(driver);
            connection = DriverManager.getConnection(url, user, pass);
            return connection;
        } catch (Exception e) {
            throw new RuntimeException("Erreur de connexion JDBC DentalSoft : " + e.getMessage(), e);
        }
    }

    /**
     * Surcharge sans arguments pour createConnection.
     */
    public static Connection createConnection() {
        return createConnection(getDefaultProperties());
    }

    /**
     * Méthode d'accès statique direct (utilisée par DentalSoftApplication & Repositories).
     */
    public static Connection getConnection() {
        return createConnection(getDefaultProperties());
    }

    public static Connection getConnection(Properties properties) {
        return createConnection(properties);
    }
}
