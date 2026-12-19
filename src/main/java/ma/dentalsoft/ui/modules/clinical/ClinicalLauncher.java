package ma.dentalsoft.ui.modules.clinical;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.service.clinical.ClinicalModule;
import ma.dentalsoft.service.agenda.api.AgendaService;
import ma.dentalsoft.service.patient.api.PatientService;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import ma.dentalsoft.service.shared.ServiceException;
import ma.dentalsoft.ui.modules.clinical.controller.ClinicalController;
import ma.dentalsoft.ui.view.palette.alert.Alert;

import javax.swing.*;
import java.awt.Component;
import java.awt.Window;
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
                new ClinicalController(createModule(connection)).open();
            } catch (Exception e) {
                Alert.error(null, "Impossible d'ouvrir le module clinique : " + e.getMessage());
            }
        });
    }

    /** Opens M4 category statistics for one medical record, or globally when the ID is null. */
    public static void showActStatistics(Component owner, UserPrincipal authenticatedPrincipal, Long idDossier) {
        SwingUtilities.invokeLater(() -> {
            if (authenticatedPrincipal == null || authenticatedPrincipal.role() != RoleType.MEDECIN
                    || authenticatedPrincipal.privileges() == null
                    || !authenticatedPrincipal.privileges().contains("CLINICAL_READ")) {
                Alert.error(owner, "Les statistiques cliniques sont réservées au médecin autorisé.");
                return;
            }
            if (idDossier != null && idDossier <= 0) {
                Alert.error(owner, "L'identifiant du dossier médical est invalide.");
                return;
            }
            SessionManager.setSession(authenticatedPrincipal);
            try {
                Connection connection = ApplicationContext.getInstance().getBean(Connection.class);
                if (connection == null || connection.isClosed())
                    throw new ServiceException("La connexion partagée à MySQL n'est pas disponible");
                ClinicalController controller = new ClinicalController(createModule(connection));
                Window window = owner == null ? null : SwingUtilities.getWindowAncestor(owner);
                new ma.dentalsoft.ui.modules.clinical.view.ActCategoryStatisticsDialog(
                        window, controller, idDossier).setVisible(true);
            } catch (Exception e) {
                Alert.error(owner, "Impossible d'ouvrir les statistiques cliniques : " + e.getMessage());
            }
        });
    }

    private static ClinicalModule createModule(Connection connection) {
        ApplicationContext context = ApplicationContext.getInstance();
        PatientService patients = context.getBean(PatientService.class);
        AgendaService agenda = context.getBean(AgendaService.class);
        JdbcTransactionManager transactions = context.getBean(JdbcTransactionManager.class);
        return new ClinicalModule(connection, patients, agenda, transactions);
    }
}
