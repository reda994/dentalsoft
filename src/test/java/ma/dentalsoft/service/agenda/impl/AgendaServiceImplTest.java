package ma.dentalsoft.service.agenda.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.agenda.Rdv;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.enums.StatutRdv;
import ma.dentalsoft.dto.agenda.request.IndisponibiliteRequest;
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
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AgendaServiceImplTest {
    private static final long DOCTOR_ID = 7L;
    private static final long DOSSIER_ID = 11L;

    @AfterEach
    void clearSession() {
        SessionManager.clear();
    }

    @Test
    void secretaryCanCreateAppointmentAndItStartsAsPlanned() {
        SessionManager.setSession(principal(RoleType.SECRETAIRE));
        Fixture fixture = new Fixture();

        Rdv created = fixture.service.create(request());

        assertEquals(99L, created.id());
        assertEquals(StatutRdv.PLANIFIE, created.statut());
        assertEquals(1, fixture.saves.get());
        assertEquals(1, fixture.connection.commits.get());
    }

    @Test
    void doctorCanCreateAppointmentInOwnAgenda() {
        SessionManager.setSession(principal(RoleType.MEDECIN, DOCTOR_ID));
        Fixture fixture = new Fixture();

        Rdv created = fixture.service.create(request());

        assertEquals(99L, created.id());
        assertEquals(1, fixture.saves.get());
        assertEquals(1, fixture.connection.commits.get());
    }

    @Test
    void doctorCannotCreateAppointmentInAnotherDoctorsAgenda() {
        SessionManager.setSession(principal(RoleType.MEDECIN, DOCTOR_ID));
        Fixture fixture = new Fixture();
        LocalDateTime start = futureStart();

        assertThrows(ServiceException.class, () -> fixture.service.create(
                new RdvRequest(DOSSIER_ID, DOCTOR_ID + 1, start, start.plusMinutes(30), "Contrôle")));

        assertEquals(0, fixture.saves.get());
        assertEquals(0, fixture.connection.commits.get());
    }

    @Test
    void doctorCannotRescheduleAnotherDoctorsAppointment() {
        SessionManager.setSession(principal(RoleType.MEDECIN, DOCTOR_ID));
        Fixture fixture = new Fixture();
        LocalDateTime start = futureStart();
        fixture.appointment.set(new Rdv(21L, DOSSIER_ID, DOCTOR_ID + 1, start,
                start.plusMinutes(30), "Contrôle", StatutRdv.PLANIFIE, null));

        assertThrows(ServiceException.class, () -> fixture.service.reschedule(21L, request()));

        assertEquals(0, fixture.connection.commits.get());
        assertEquals(1, fixture.connection.rollbacks.get());
    }

    @Test
    void arrivedOrInProgressAppointmentCannotBeRescheduled() {
        SessionManager.setSession(principal(RoleType.SECRETAIRE));
        LocalDateTime start = futureStart();

        for (StatutRdv status : List.of(StatutRdv.ARRIVE, StatutRdv.EN_COURS)) {
            Fixture fixture = new Fixture();
            fixture.appointment.set(new Rdv(21L, DOSSIER_ID, DOCTOR_ID, start,
                    start.plusMinutes(30), "Contrôle", status, start.minusMinutes(5)));

            assertThrows(ServiceException.class, () -> fixture.service.reschedule(21L, request()));

            assertEquals(1, fixture.connection.rollbacks.get());
        }
    }

    @Test
    void overlappingDoctorSlotIsRejectedAndTransactionRollsBack() {
        SessionManager.setSession(principal(RoleType.SECRETAIRE));
        Fixture fixture = new Fixture();
        fixture.doctorOverlap.set(true);

        ServiceException error = assertThrows(ServiceException.class,
                () -> fixture.service.create(request()));

        assertEquals("Ce créneau est déjà réservé. Veuillez choisir une autre date ou un autre horaire.",
                error.getMessage());
        assertEquals(0, fixture.saves.get());
        assertEquals(1, fixture.connection.rollbacks.get());
    }

    @Test
    void secretaryCanChangeAppointmentStatusAndRepeatedStatusIsIdempotent() {
        SessionManager.setSession(principal(RoleType.SECRETAIRE));
        Fixture fixture = new Fixture();
        fixture.appointment.set(new Rdv(21L, DOSSIER_ID, DOCTOR_ID, futureStart(), futureStart().plusMinutes(30),
                "Contrôle", StatutRdv.PLANIFIE, null));

        fixture.service.transition(21L, StatutRdv.CONFIRME);
        fixture.service.transition(21L, StatutRdv.CONFIRME);

        assertEquals(StatutRdv.CONFIRME, fixture.appointment.get().statut());
        assertEquals(1, fixture.statusUpdates.get());
    }

    @Test
    void doctorCanChangeStatusForOwnAppointment() {
        SessionManager.setSession(principal(RoleType.MEDECIN, DOCTOR_ID));
        Fixture fixture = new Fixture();
        fixture.appointment.set(new Rdv(21L, DOSSIER_ID, DOCTOR_ID, futureStart(), futureStart().plusMinutes(30),
                "Contrôle", StatutRdv.PLANIFIE, null));

        fixture.service.transition(21L, StatutRdv.CONFIRME);

        assertEquals(1, fixture.statusUpdates.get());
        assertEquals(StatutRdv.CONFIRME, fixture.appointment.get().statut());
    }

    @Test
    void doctorCannotChangeStatusForAnotherDoctorsAppointment() {
        SessionManager.setSession(principal(RoleType.MEDECIN, DOCTOR_ID));
        Fixture fixture = new Fixture();
        fixture.appointment.set(new Rdv(21L, DOSSIER_ID, DOCTOR_ID + 1, futureStart(), futureStart().plusMinutes(30),
                "Contrôle", StatutRdv.PLANIFIE, null));

        assertThrows(ServiceException.class, () -> fixture.service.transition(21L, StatutRdv.CONFIRME));

        assertEquals(0, fixture.statusUpdates.get());
        assertEquals(StatutRdv.PLANIFIE, fixture.appointment.get().statut());
        assertEquals(1, fixture.connection.rollbacks.get());
    }

    @Test
    void doctorCannotManageAnotherDoctorsUnavailability() {
        SessionManager.setSession(principal(RoleType.MEDECIN));
        Fixture fixture = new Fixture();
        LocalDateTime start = futureStart();

        assertThrows(ServiceException.class, () -> fixture.service.createUnavailability(
                new IndisponibiliteRequest(DOCTOR_ID, start, start.plusHours(1), "Congé")));

        assertEquals(0, fixture.connection.commits.get());
    }

    @Test
    void doctorCanListAffectedAppointmentsOnlyForOwnUnavailability() {
        SessionManager.setSession(principal(RoleType.MEDECIN, DOCTOR_ID));
        Fixture fixture = new Fixture();
        LocalDateTime start = futureStart();

        assertEquals(List.of(), fixture.service.findAppointmentsAffectedByUnavailability(
                DOCTOR_ID, start, start.plusHours(1)));
        assertThrows(ServiceException.class, () -> fixture.service.findAppointmentsAffectedByUnavailability(
                DOCTOR_ID + 1, start, start.plusHours(1)));
    }

    @Test
    void invalidTimeRangeIsRejectedBeforeOpeningBookingTransaction() {
        SessionManager.setSession(principal(RoleType.SECRETAIRE));
        Fixture fixture = new Fixture();
        LocalDateTime start = futureStart();

        assertThrows(ServiceException.class, () -> fixture.service.create(
                new RdvRequest(DOSSIER_ID, DOCTOR_ID, start, start, "Contrôle")));

        assertEquals(0, fixture.connection.commits.get());
        assertEquals(0, fixture.connection.rollbacks.get());
        assertEquals(0, fixture.saves.get());
    }

    private static RdvRequest request() {
        LocalDateTime start = futureStart();
        return new RdvRequest(DOSSIER_ID, DOCTOR_ID, start, start.plusMinutes(30), "Contrôle");
    }

    private static LocalDateTime futureStart() {
        return LocalDateTime.now().plusDays(1).withSecond(0).withNano(0);
    }

    private static UserPrincipal principal(RoleType role) {
        return principal(role, 19L);
    }

    private static UserPrincipal principal(RoleType role, long id) {
        return new UserPrincipal(id, "Utilisateur test", "test@example.ma", "test", role, null,
                List.of("AGENDA_MANAGE"), null, null, List.of(role));
    }

    private static final class Fixture {
        final AtomicReference<Rdv> appointment = new AtomicReference<>();
        final AtomicBoolean doctorOverlap = new AtomicBoolean();
        final AtomicInteger saves = new AtomicInteger();
        final AtomicInteger statusUpdates = new AtomicInteger();
        final TxConnection connection = new TxConnection();
        final AgendaServiceImpl service;

        Fixture() {
            RdvRepo rdvs = (RdvRepo) Proxy.newProxyInstance(RdvRepo.class.getClassLoader(),
                    new Class<?>[]{RdvRepo.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "doctorActive", "dossierExistsAndPatientActive" -> true;
                        case "hasOverlap" -> doctorOverlap.get();
                        case "overlapsUnavailability", "dossierHasOverlap" -> false;
                        case "lockDoctor" -> null;
                        case "save" -> {
                            saves.incrementAndGet();
                            Rdv value = (Rdv) args[0];
                            Rdv saved = new Rdv(99L, value.dossierId(), value.medecinId(), value.debut(),
                                    value.fin(), value.motif(), value.statut(), value.arriveeAt());
                            appointment.set(saved);
                            yield saved;
                        }
                        case "findById", "findByIdForUpdate" -> Optional.ofNullable(appointment.get());
                        case "updateStatus" -> {
                            statusUpdates.incrementAndGet();
                            Rdv current = appointment.get();
                            appointment.set(new Rdv(current.id(), current.dossierId(), current.medecinId(),
                                    current.debut(), current.fin(), current.motif(), (StatutRdv) args[1],
                                    (LocalDateTime) args[2]));
                            yield true;
                        }
                        case "findByPeriod", "findQueue", "findAgendaEntries", "findQueueEntries",
                             "searchAgendaEntries", "findAffectedAgendaEntries" -> List.of();
                        case "toString" -> "RdvRepoTestDouble";
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
            IndisponibiliteRepo indisponibilites = (IndisponibiliteRepo) Proxy.newProxyInstance(
                    IndisponibiliteRepo.class.getClassLoader(), new Class<?>[]{IndisponibiliteRepo.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "findByPeriod" -> List.of();
                        case "hasOverlap", "deactivate" -> false;
                        case "toString" -> "IndisponibiliteRepoTestDouble";
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
            service = new AgendaServiceImpl(rdvs, indisponibilites,
                    new JdbcTransactionManager(connection.proxy));
        }
    }

    private static final class TxConnection {
        final AtomicBoolean autoCommit = new AtomicBoolean(true);
        final AtomicInteger commits = new AtomicInteger();
        final AtomicInteger rollbacks = new AtomicInteger();
        final Connection proxy = (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (ignored, method, args) -> switch (method.getName()) {
                    case "getAutoCommit" -> autoCommit.get();
                    case "setAutoCommit" -> { autoCommit.set((boolean) args[0]); yield null; }
                    case "commit" -> { commits.incrementAndGet(); yield null; }
                    case "rollback" -> { rollbacks.incrementAndGet(); yield null; }
                    case "toString" -> "ConnectionTestDouble";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
