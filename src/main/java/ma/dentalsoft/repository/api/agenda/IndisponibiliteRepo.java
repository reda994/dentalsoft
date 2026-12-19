package ma.dentalsoft.repository.api.agenda;

import ma.dentalsoft.domain.agenda.Indisponibilite;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IndisponibiliteRepo {
    List<Indisponibilite> findByPeriod(long medecinId, LocalDateTime debut, LocalDateTime fin);
    List<Indisponibilite> findAllByDoctor(long medecinId);
    Optional<Indisponibilite> findById(long id, long medecinId);
    boolean hasOverlap(long medecinId, LocalDateTime debut, LocalDateTime fin);
    boolean hasOverlap(long medecinId, LocalDateTime debut, LocalDateTime fin, Long excludedId);
    Indisponibilite save(Indisponibilite item);
    boolean update(Indisponibilite item);
    boolean deactivate(long id, long medecinId);
}
