package ma.dentalsoft.service.agenda.api;

import ma.dentalsoft.domain.agenda.Rdv;
import ma.dentalsoft.domain.agenda.Indisponibilite;
import ma.dentalsoft.domain.enums.StatutRdv;
import ma.dentalsoft.dto.agenda.request.RdvRequest;
import ma.dentalsoft.dto.agenda.request.IndisponibiliteRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface AgendaService {
    List<Rdv> findByPeriod(long medecinId, LocalDateTime debut, LocalDateTime fin);
    List<Rdv> findToday(long medecinId, LocalDate date);
    List<Rdv> findQueue(long medecinId, LocalDate date);
    Rdv findById(long id);
    Rdv create(RdvRequest request);
    Rdv reschedule(long id, RdvRequest request);
    void transition(long id, StatutRdv next);
    void markArrived(long id);
    List<Indisponibilite> findUnavailabilities(long medecinId, LocalDateTime debut, LocalDateTime fin);
    Indisponibilite createUnavailability(IndisponibiliteRequest request);
    void cancelUnavailability(long id, long medecinId);
}
