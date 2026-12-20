package ma.dentalsoft.service.clinical;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.enums.StatutRdv;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.repository.mySql.agenda.IndisponibiliteRepoImpl;
import ma.dentalsoft.repository.mySql.agenda.RdvRepoImpl;
import ma.dentalsoft.repository.mySql.clinical.ConsultationRepoImpl;
import ma.dentalsoft.repository.mySql.clinical.ActeRepoImpl;
import ma.dentalsoft.repository.mySql.clinical.InterventionRepoImpl;
import ma.dentalsoft.repository.mySql.patient.DossierMedicalRepoImpl;
import ma.dentalsoft.repository.mySql.patient.PatientRepoImpl;
import ma.dentalsoft.service.agenda.impl.AgendaServiceImpl;
import ma.dentalsoft.service.clinical.impl.ConsultationServiceImpl;
import ma.dentalsoft.service.clinical.impl.InterventionServiceImpl;
import ma.dentalsoft.dto.clinical.InterventionDTO;
import ma.dentalsoft.service.patient.impl.PatientServiceImpl;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ConsultationAgendaMySqlIntegrationTest {
    @Test
    void createsConsultationAfterAgendaStartsAppointmentAndCountsItsActStatistics() throws Exception {
        Properties properties = new Properties();
        String testUrl = System.getProperty("jdbc.test.url");
        assumeTrue(testUrl != null && testUrl.matches("(?i)^jdbc:mysql://[^/]+/[^?]*_test(?:\\?.*)?$"),
                "Configure jdbc.test.url to an explicitly disposable MySQL database ending in _test");
        properties.setProperty("jdbc.url", testUrl);
        properties.setProperty("jdbc.user", System.getProperty("jdbc.test.user", ""));
        properties.setProperty("jdbc.password", System.getProperty("jdbc.test.password", ""));

        try (Connection connection = DriverManager.getConnection(properties.getProperty("jdbc.url"),
                properties.getProperty("jdbc.user"), properties.getProperty("jdbc.password"))) {
            assumeTrue(connection != null, "MySQL indisponible");
            connection.setAutoCommit(false);
            try {
                long doctorId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_utilisateur FROM medecins ORDER BY id_utilisateur LIMIT 1");
                     ResultSet result = statement.executeQuery()) {
                    assumeTrue(result.next(), "Aucun médecin de test dans la base");
                    doctorId = result.getLong(1);
                }

                long secretaryId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_utilisateur FROM secretaires ORDER BY id_utilisateur LIMIT 1");
                     ResultSet result = statement.executeQuery()) {
                    assumeTrue(result.next(), "Aucune secrétaire de test dans la base");
                    secretaryId = result.getLong(1);
                }

                long dossierId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_dossier FROM dossiers_medicaux ORDER BY id_dossier LIMIT 1");
                     ResultSet result = statement.executeQuery()) {
                    assumeTrue(result.next(), "Aucun dossier de test dans la base");
                    dossierId = result.getLong(1);
                }

                LocalDateTime now = LocalDateTime.now();
                long rdvId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO rdv(id_dossier,id_medecin,debut,fin,motif,statut,arrivee_at) VALUES(?,?,?,?,?,'ARRIVE',?)",
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setLong(1, dossierId);
                    statement.setLong(2, doctorId);
                    statement.setTimestamp(3, Timestamp.valueOf(now.minusMinutes(5)));
                    statement.setTimestamp(4, Timestamp.valueOf(now.plusMinutes(20)));
                    statement.setString(5, "Test intégration M4");
                    statement.setTimestamp(6, Timestamp.valueOf(now.minusMinutes(2)));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) { keys.next(); rdvId = keys.getLong(1); }
                }

                JdbcTransactionManager transactions = new JdbcTransactionManager(connection);
                var agenda = new AgendaServiceImpl(new RdvRepoImpl(connection),
                        new IndisponibiliteRepoImpl(connection), transactions);
                SessionManager.setSession(new UserPrincipal(secretaryId, "Secrétaire test", "secretariat@test.ma",
                        "secretaire.test", RoleType.SECRETAIRE, null, List.of("AGENDA_MANAGE"),
                        null, null, List.of(RoleType.SECRETAIRE)));
                agenda.transition(rdvId, StatutRdv.EN_COURS);

                SessionManager.setSession(new UserPrincipal(doctorId, "Médecin test", "test@example.ma",
                        "medecin.test", RoleType.MEDECIN, null,
                        List.of("CLINICAL_READ", "CLINICAL_WRITE", "PATIENT_READ", "AGENDA_MANAGE"),
                        null, null, List.of(RoleType.MEDECIN)));
                var patients = new PatientServiceImpl(new PatientRepoImpl(connection),
                        new DossierMedicalRepoImpl(connection), transactions);
                var consultations = new ConsultationServiceImpl(new ConsultationRepoImpl(connection), patients,
                        transactions, agenda);

                ConsultationDTO created = consultations.create(new ConsultationDTO(null, dossierId, null, rdvId,
                        now, "Test intégration RDV", "BROUILLON"));

                assertNotNull(created.idConsultation());
                assertEquals("BROUILLON", created.statut());
                assertEquals(StatutRdv.EN_COURS, agenda.findById(rdvId).statut());

                var actes = new ActeRepoImpl(connection);
                var selectedAct = actes.findActive().stream().findFirst().orElse(null);
                assumeTrue(selectedAct != null, "Aucun acte actif dans le catalogue de test");
                var interventionRepo = new InterventionRepoImpl(connection);
                var dossierStatsBefore = interventionRepo.statisticsByActCategoryForDossier(dossierId);
                var previous = dossierStatsBefore.stream()
                        .filter(stat -> stat.categorie().equals(selectedAct.getCategorie())).findFirst().orElseThrow();
                var interventions = new InterventionServiceImpl(interventionRepo,
                        new ConsultationRepoImpl(connection), actes, transactions);
                interventions.add(new InterventionDTO(null, created.idConsultation(), selectedAct.getIdActe(),
                        null, "BF42-TEST", 2, null));
                assertTrue(consultations.validate(created.idConsultation()));

                var dossierStatsAfter = interventionRepo.statisticsByActCategoryForDossier(dossierId);
                var actual = dossierStatsAfter.stream()
                        .filter(stat -> stat.categorie().equals(selectedAct.getCategorie())).findFirst().orElseThrow();
                assertEquals(previous.nombreInterventions() + 1, actual.nombreInterventions());
                assertEquals(previous.quantiteTotale() + 2, actual.quantiteTotale());
                BigDecimal expectedAmount = previous.montantTotal()
                        .add(selectedAct.getPrixBase().multiply(BigDecimal.valueOf(2)))
                        .setScale(2, RoundingMode.HALF_UP);
                assertEquals(0, expectedAmount.compareTo(actual.montantTotal()));

                var dashboardStats = interventionRepo.statisticsByActCategory();
                assertTrue(dashboardStats.stream().anyMatch(stat -> stat.categorie().equals(selectedAct.getCategorie())
                        && stat.nombreInterventions() >= actual.nombreInterventions()));
            } finally {
                connection.rollback();
                SessionManager.clear();
            }
        }
    }
}
