package ma.dentalsoft.ui.modules.clinical;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.service.clinical.ClinicalModule;
import ma.dentalsoft.service.shared.ServiceException;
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

    public static void open() {
        SwingUtilities.invokeLater(() -> {
            var principal = SessionManager.getSession();
            if (principal == null || principal.role() != RoleType.MEDECIN) {
                Alert.error(null, "Le module clinique est réservé au médecin connecté.");
                return;
            }
            try {
                Connection connection = ApplicationContext.getInstance().getBean(Connection.class);
                if (connection == null || connection.isClosed())
                    throw new ServiceException("La connexion partagée à MySQL n'est pas disponible");
                new ClinicalController(new ClinicalModule(connection)).open();
            } catch (Exception e) {
                Alert.error(null, "Impossible d'ouvrir le module clinique : " + e.getMessage());
            }
        });
    }
}
