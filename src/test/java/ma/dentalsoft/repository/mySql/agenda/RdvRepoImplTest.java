package ma.dentalsoft.repository.mySql.agenda;

import ma.dentalsoft.domain.enums.StatutRdv;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RdvRepoImplTest {
    @Test
    void statusEnumIsBoundAsItsMysqlEnumName() {
        JdbcCapture jdbc = new JdbcCapture();
        RdvRepoImpl repository = new RdvRepoImpl(jdbc.connection);

        assertTrue(repository.updateStatus(8L, StatutRdv.CONFIRME, null));

        assertEquals("CONFIRME", jdbc.parameters.get(1));
        assertEquals(8L, jdbc.parameters.get(3));
    }

    @Test
    void agendaSearchBindsPatientTextAndStatusAsParameters() {
        JdbcCapture jdbc = new JdbcCapture();
        RdvRepoImpl repository = new RdvRepoImpl(jdbc.connection);
        LocalDateTime from = LocalDateTime.of(2026, 12, 1, 0, 0);
        LocalDateTime to = from.plusMonths(1);

        repository.searchAgendaEntries(from, to, 7L, StatutRdv.PLANIFIE, "Amina");

        assertTrue(jdbc.sql.contains("CONCAT_WS"));
        assertEquals("PLANIFIE", jdbc.parameters.get(4));
        assertEquals("%Amina%", jdbc.parameters.get(5));
        assertEquals("%Amina%", jdbc.parameters.get(6));
    }

    @Test
    void affectedAppointmentsUseAnOverlapRangeAndDoctorFilter() {
        JdbcCapture jdbc = new JdbcCapture();
        RdvRepoImpl repository = new RdvRepoImpl(jdbc.connection);
        LocalDateTime from = LocalDateTime.of(2026, 12, 1, 10, 0);
        LocalDateTime to = from.plusHours(2);

        repository.findAffectedAgendaEntries(7L, from, to);

        assertTrue(jdbc.sql.contains("r.id_medecin=? AND r.debut<? AND r.fin>?"));
        assertTrue(jdbc.sql.contains("r.statut NOT IN ('ANNULE','ABSENT','TERMINE')"));
        assertEquals(7L, jdbc.parameters.get(1));
        assertEquals(java.sql.Timestamp.valueOf(to), jdbc.parameters.get(2));
        assertEquals(java.sql.Timestamp.valueOf(from), jdbc.parameters.get(3));
    }

    @Test
    void queueContainsOnlyArrivedPatientsAndKeepsArrivalOrder() {
        JdbcCapture jdbc = new JdbcCapture();
        RdvRepoImpl repository = new RdvRepoImpl(jdbc.connection);
        LocalDateTime from = LocalDateTime.of(2026, 12, 1, 0, 0);
        LocalDateTime to = from.plusDays(1);

        repository.findQueueEntries(from, to, 7L);

        assertTrue(jdbc.sql.contains("r.statut='ARRIVE'"));
        assertTrue(jdbc.sql.contains("ORDER BY r.arrivee_at,r.debut,r.id_rdv"));
        assertFalse(jdbc.sql.contains("'PLANIFIE'"));
        assertFalse(jdbc.sql.contains("'EN_COURS'"));
    }

    @Test
    void domainQueueAlsoExcludesPatientsAlreadyInConsultation() {
        JdbcCapture jdbc = new JdbcCapture();
        RdvRepoImpl repository = new RdvRepoImpl(jdbc.connection);
        LocalDateTime from = LocalDateTime.of(2026, 12, 1, 0, 0);

        repository.findQueue(7L, from, from.plusDays(1));

        assertTrue(jdbc.sql.contains("statut='ARRIVE'"));
        assertTrue(jdbc.sql.contains("ORDER BY arrivee_at,debut,id_rdv"));
        assertFalse(jdbc.sql.contains("'EN_COURS'"));
    }

    @Test
    void activeDoctorMustHaveTheDoctorRole() {
        JdbcCapture jdbc = new JdbcCapture();
        RdvRepoImpl repository = new RdvRepoImpl(jdbc.connection);

        repository.doctorActive(7L);

        assertTrue(jdbc.sql.contains("JOIN utilisateur_roles"));
        assertTrue(jdbc.sql.contains("r.type='MEDECIN'"));
        assertEquals(7L, jdbc.parameters.get(1));
    }

    private static final class JdbcCapture {
        final Map<Integer, Object> parameters = new HashMap<>();
        String sql;
        final Connection connection = (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    if (method.getName().equals("prepareStatement")) {
                        sql = (String) args[0];
                        return statement();
                    }
                    if (method.getName().equals("toString")) return "ConnectionCapture";
                    throw new UnsupportedOperationException(method.getName());
                });

        private PreparedStatement statement() {
            return (PreparedStatement) Proxy.newProxyInstance(PreparedStatement.class.getClassLoader(),
                    new Class<?>[]{PreparedStatement.class}, (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "setString", "setLong", "setObject", "setTimestamp" -> {
                                parameters.put((Integer) args[0], args[1]);
                                return null;
                            }
                            case "executeUpdate" -> { return 1; }
                            case "executeQuery" -> { return emptyResultSet(); }
                            case "close" -> { return null; }
                            case "toString" -> { return "PreparedStatementCapture"; }
                            default -> throw new UnsupportedOperationException(method.getName());
                        }
                    });
        }

        private ResultSet emptyResultSet() {
            return (ResultSet) Proxy.newProxyInstance(ResultSet.class.getClassLoader(),
                    new Class<?>[]{ResultSet.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> false;
                        case "close" -> null;
                        case "toString" -> "ResultSetCapture";
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }
}
