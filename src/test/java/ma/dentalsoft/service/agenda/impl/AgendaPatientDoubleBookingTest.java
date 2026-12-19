package ma.dentalsoft.service.agenda.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.agenda.request.RdvRequest;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.repository.api.agenda.IndisponibiliteRepo;
import ma.dentalsoft.repository.api.agenda.RdvRepo;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AgendaPatientDoubleBookingTest {
    @AfterEach
    void clearSession() {
        SessionManager.clear();
    }

    @Test
    void rejectsPatientConflictAfterLockingDoctorAndDossierWithinTransaction() {
        SessionManager.setSession(new UserPrincipal(19L, "Secrétaire", "test@example.ma", "test",
                RoleType.SECRETAIRE, null, List.of("AGENDA_MANAGE"), null, null,
                List.of(RoleType.SECRETAIRE)));
        List<String> transactionalCalls = new ArrayList<>();
        AtomicBoolean autoCommit = new AtomicBoolean(true);
        AtomicInteger saves = new AtomicInteger();
        AtomicInteger rollbacks = new AtomicInteger();

        RdvRepo rdvs = (RdvRepo) Proxy.newProxyInstance(RdvRepo.class.getClassLoader(),
                new Class<?>[]{RdvRepo.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "doctorActive", "dossierExistsAndPatientActive" -> {
                        if (!autoCommit.get()) transactionalCalls.add(method.getName());
                        yield true;
                    }
                    case "lockDoctor" -> { transactionalCalls.add("lockDoctor"); yield null; }
                    case "dossierHasOverlap" -> { transactionalCalls.add("dossierHasOverlap"); yield true; }
                    case "hasOverlap", "overlapsUnavailability" -> false;
                    case "save" -> { saves.incrementAndGet(); yield null; }
                    case "toString" -> "DoubleBookingRdvRepo";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        IndisponibiliteRepo unavailabilities = (IndisponibiliteRepo) Proxy.newProxyInstance(
                IndisponibiliteRepo.class.getClassLoader(), new Class<?>[]{IndisponibiliteRepo.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("toString")) return "DoubleBookingUnavailabilityRepo";
                    throw new UnsupportedOperationException(method.getName());
                });
        Connection connection = (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getAutoCommit" -> autoCommit.get();
                    case "setAutoCommit" -> { autoCommit.set((boolean) args[0]); yield null; }
                    case "rollback" -> { rollbacks.incrementAndGet(); yield null; }
                    case "commit", "toString" -> null;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        AgendaServiceImpl service = new AgendaServiceImpl(rdvs, unavailabilities,
                new JdbcTransactionManager(connection));
        LocalDateTime start = LocalDateTime.now().plusDays(1).withSecond(0).withNano(0);
        RdvRequest request = new RdvRequest(11L, 7L, start, start.plusMinutes(30), "Contrôle");

        ServiceException error = assertThrows(ServiceException.class, () -> service.create(request));

        assertEquals("Ce patient a déjà un rendez-vous à cette date et à cet horaire.", error.getMessage());
        assertEquals(List.of("lockDoctor", "dossierHasOverlap"), transactionalCalls);
        assertEquals(0, saves.get());
        assertEquals(1, rollbacks.get());
    }
}