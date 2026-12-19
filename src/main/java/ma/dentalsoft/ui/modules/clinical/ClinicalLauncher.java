package ma.dentalsoft.ui.modules.clinical;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.service.clinical.ClinicalModule;
import ma.dentalsoft.service.shared.ServiceException;
import ma.dentalsoft.service.patient.api.PatientService;
import ma.dentalsoft.ui.modules.clinical.controller.ClinicalController;
import ma.dentalsoft.ui.view.palette.alert.Alert;

import javax.swing.*;
import java.sql.Connection;

/**
 * Point d'entrée M4 à appeler depuis le tableau de bord après authentification.
 */
public final class ClinicalLauncher {
    private ClinicalLauncher() {
    }

    public static void open(UserPrincipal authenticatedPrincipal) {
        SwingUtilities.invokeLater(() -> {
            if (authenticatedPrincipal == null || authenticatedPrincipal.role() != RoleType.MEDECIN
                    || authenticatedPrincipal.privileges() == null
                    || !authenticatedPrincipal.privileges().contains("CLINICAL_WRITE")) {
                Alert.error(null, "Le module clinique est réservé au médecin connecté.");
                return;
            }
            SessionManager.setSession(authenticatedPrincipal);
            try {
                Connection connection = ApplicationContext.getInstance().getBean(Connection.class);
                if (connection == null || connection.isClosed())
                    throw new ServiceException("La connexion partagée à MySQL n'est pas disponible");
                new ClinicalController(new ClinicalModule(connection,
                        ApplicationContext.getInstance().getBean(ma.dentalsoft.service.shared.transaction.JdbcTransactionManager.class),
                        ApplicationContext.getInstance().getBean(PatientService.class))).open();
            } catch (Exception e) {
                Alert.error(null, "Impossible d'ouvrir le module clinique : " + e.getMessage());
            }
        });
    }
}
