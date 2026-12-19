package ma.dentalsoft.repository.api.agenda;

import ma.dentalsoft.domain.agenda.Indisponibilite;
import java.time.LocalDateTime;
import java.util.List;

public interface IndisponibiliteRepo {
    List<Indisponibilite> findByPeriod(long medecinId, LocalDateTime debut, LocalDateTime fin);
    boolean hasOverlap(long medecinId, LocalDateTime debut, LocalDateTime fin);
    Indisponibilite save(Indisponibilite item);
    boolean deactivate(long id, long medecinId);
}
