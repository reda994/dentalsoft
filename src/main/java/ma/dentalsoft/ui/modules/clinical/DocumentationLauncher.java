package ma.dentalsoft.ui.modules.clinical;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.repository.mySql.certificats.CertificatRepoImpl;
import ma.dentalsoft.repository.mySql.medicaments.MedicamentRepoImpl;
import ma.dentalsoft.repository.mySql.ordonnances.OrdonnanceRepoImpl;
import ma.dentalsoft.service.certificats.impl.CertificatServiceImpl;
import ma.dentalsoft.service.clinical.ClinicalModule;
import ma.dentalsoft.service.agenda.api.AgendaService;
import ma.dentalsoft.service.medicaments.impl.MedicamentServiceImpl;
import ma.dentalsoft.service.ordonnances.impl.OrdonnanceServiceImpl;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import ma.dentalsoft.service.patient.api.PatientService;
import ma.dentalsoft.ui.modules.certificats.controller.impl.CertificatControllerImpl;
import ma.dentalsoft.ui.modules.certificats.view.CertificatView;
import ma.dentalsoft.ui.modules.medicaments.controller.impl.MedicamentControllerImpl;
import ma.dentalsoft.ui.modules.medicaments.view.MedicamentView;
import ma.dentalsoft.ui.modules.ordonnances.controller.impl.OrdonnanceControllerImpl;
import ma.dentalsoft.ui.modules.ordonnances.view.OrdonnanceView;
import ma.dentalsoft.ui.view.palette.alert.Alert;

import javax.swing.*;
import java.awt.*;
import java.sql.Connection;

/** Opens M5 tools for the authenticated doctor, reusing the application's JDBC connection. */
public final class DocumentationLauncher {
    private DocumentationLauncher() {}

    public static void open(UserPrincipal principal) {
        SwingUtilities.invokeLater(() -> {
            if (principal == null || principal.role() != RoleType.MEDECIN
                    || principal.privileges() == null
                    || !principal.privileges().contains("CLINICAL_WRITE")
                    || !principal.privileges().contains("CLINICAL_READ")) {
                Alert.error(null, "Le module documents est réservé au médecin connecté.");
                return;
            }
            SessionManager.setSession(principal);
            try {
                ApplicationContext context = ApplicationContext.getInstance();
                Connection connection = context.getBean(Connection.class);
                if (connection == null || connection.isClosed())
                    throw new IllegalStateException("La connexion partagée à MySQL n'est pas disponible");

                JdbcTransactionManager transactions = context.getBean(JdbcTransactionManager.class);
                ClinicalModule clinical = new ClinicalModule(connection, context.getBean(PatientService.class),
                        context.getBean(AgendaService.class), transactions);
                var medicaments = new MedicamentServiceImpl(new MedicamentRepoImpl(connection));
                var ordonnances = new OrdonnanceServiceImpl(new OrdonnanceRepoImpl(connection),
                        new MedicamentRepoImpl(connection), clinical.consultationLookup(), transactions);
                var certificats = new CertificatServiceImpl(new CertificatRepoImpl(connection),
                        clinical.consultationLookup());

                JTabbedPane tabs = new JTabbedPane();
                tabs.addTab("Médicaments", new MedicamentView(new MedicamentControllerImpl(medicaments)));
                var patients = context.getBean(ma.dentalsoft.ui.modules.patient.controller.api.PatientController.class);
                tabs.addTab("Ordonnances", new OrdonnanceView(new OrdonnanceControllerImpl(ordonnances), patients));
                tabs.addTab("Certificats", new CertificatView(new CertificatControllerImpl(certificats), patients));
                JFrame frame = new JFrame("DentalSoft — Documents médicaux");
                frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                frame.setContentPane(tabs);
                frame.setMinimumSize(new Dimension(950, 650));
                frame.setSize(1120, 760);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
            } catch (Exception exception) {
                Alert.error(null, "Impossible d'ouvrir les documents : " + exception.getMessage());
            }
        });
    }
}
