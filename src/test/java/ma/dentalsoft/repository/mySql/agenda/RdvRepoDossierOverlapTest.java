package ma.dentalsoft.repository.mySql.agenda;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RdvRepoDossierOverlapTest {
    @Test
    void locksMedicalRecordBeforeCheckingPatientAppointmentOverlap() {
        List<String> queries = new ArrayList<>();
        Connection connection = connection(queries);
        RdvRepoImpl repository = new RdvRepoImpl(connection);
        LocalDateTime start = LocalDateTime.of(2026, 12, 20, 10, 0);

        boolean overlap = repository.dossierHasOverlap(11L, start, start.plusMinutes(30), null);

        assertFalse(overlap);
        assertEquals(2, queries.size());
        assertTrue(queries.get(0).contains("FROM dossiers_medicaux WHERE id_dossier=? FOR UPDATE"));
        assertTrue(queries.get(1).contains("FROM rdv WHERE id_dossier=? AND debut<? AND fin>?"));
    }

    private Connection connection(List<String> queries) {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    if (method.getName().equals("prepareStatement")) {
                        String sql = (String) args[0];
                        queries.add(sql);
                        return statement(sql);
                    }
                    if (method.getName().equals("toString")) return "DossierOverlapConnection";
                    throw new UnsupportedOperationException(method.getName());
                });
    }

    private PreparedStatement statement(String sql) {
        return (PreparedStatement) Proxy.newProxyInstance(PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setLong", "setTimestamp", "setObject", "close" -> { return null; }
                        case "executeQuery" -> { return resultSet(sql.contains("FOR UPDATE")); }
                        case "toString" -> { return "DossierOverlapStatement"; }
                        default -> throw new UnsupportedOperationException(method.getName());
                    }
                });
    }

    private ResultSet resultSet(boolean hasRow) {
        AtomicBoolean first = new AtomicBoolean(true);
        return (ResultSet) Proxy.newProxyInstance(ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "next" -> first.getAndSet(false) && hasRow;
                    case "close" -> null;
                    case "toString" -> "DossierOverlapResultSet";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}