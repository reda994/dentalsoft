package ma.dentalsoft.service.certificats;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.certificats.Certificat;
import ma.dentalsoft.domain.certificats.CertificatStatut;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.repository.api.certificats.CertificatRepo;
import ma.dentalsoft.service.certificats.impl.CertificatServiceImpl;
import ma.dentalsoft.service.shared.ServiceException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CertificatServiceValidationTest {
    private final FakeRepo repo = new FakeRepo();
    private CertificatServiceImpl service;

    @BeforeEach void setUp() {
        SessionManager.setSession(new UserPrincipal(4L, "Docteur", "d@x.test", "doc", RoleType.MEDECIN,
                null, List.of("CLINICAL_WRITE"), null, LocalDateTime.now(), List.of(RoleType.MEDECIN)));
        service = new CertificatServiceImpl(repo, id -> id != null && id == 12L);
    }
    @AfterEach void clear() { SessionManager.clear(); }

    @Test void requiresMotiveAndValidDates() {
        LocalDate day = LocalDate.of(2026, 12, 19);
        assertThrows(ServiceException.class, () -> service.createDraft(12L, day, day, null));
        assertThrows(ServiceException.class, () -> service.createDraft(12L, day, day, "  "));
        assertThrows(ServiceException.class, () -> service.createDraft(12L, day, day.minusDays(1), "Repos"));
        assertThrows(ServiceException.class, () -> service.createDraft(11L, day, day, "Repos"));
    }

    @Test void allowsSameDayAndInclusiveDurationInDocument() {
        LocalDate start = LocalDate.of(2026, 12, 10);
        Certificat sameDay = certificate(start, start);
        repo.value = sameDay;
        assertTrue(service.preparePrint(3L).html().contains("1 jour(s)"));
        repo.value = certificate(start, start.plusDays(2));
        assertTrue(service.preparePrint(3L).html().contains("3 jour(s)"));
    }

    private Certificat certificate(LocalDate start, LocalDate end) {
        return new Certificat(3L, 12L, "Patient Test", "Docteur Test", start, end, "Repos",
                LocalDateTime.now(), LocalDateTime.now(), CertificatStatut.EMIS);
    }

    private static final class FakeRepo implements CertificatRepo {
        private Certificat value;
        public List<Certificat> findAll() { return List.of(); }
        public Certificat findById(Long id) { return value; }
        public Certificat createDraft(Long consultationId, LocalDate start, LocalDate end, String motive) {
            return new Certificat(1L, consultationId, "Patient", "Docteur", start, end, motive,
                    LocalDateTime.now(), null, CertificatStatut.BROUILLON);
        }
        public boolean updateDraft(Long id, LocalDate start, LocalDate end, String motive) { return true; }
        public boolean markIssued(Long id, LocalDateTime issued) { return true; }
    }
}
