package ma.dentalsoft.repository.api.agenda;

import ma.dentalsoft.domain.agenda.Rdv;
import ma.dentalsoft.domain.enums.StatutRdv;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RdvRepo {
    Optional<Rdv> findById(long id);
    List<Rdv> findByPeriod(long medecinId, LocalDateTime debut, LocalDateTime fin);
    List<Rdv> findQueue(long medecinId, LocalDateTime debut, LocalDateTime fin);
    boolean hasOverlap(long medecinId, LocalDateTime debut, LocalDateTime fin, Long excludedId);
    boolean overlapsUnavailability(long medecinId, LocalDateTime debut, LocalDateTime fin);
    boolean dossierExistsAndPatientActive(long dossierId);
    boolean doctorActive(long medecinId);
    Rdv save(Rdv rdv);
    boolean update(Rdv rdv);
    boolean updateStatus(long id, StatutRdv status, LocalDateTime arrivedAt);
    void lockDoctor(long medecinId);
}
