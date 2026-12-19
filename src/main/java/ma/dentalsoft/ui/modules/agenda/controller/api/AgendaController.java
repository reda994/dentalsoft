package ma.dentalsoft.ui.modules.agenda.controller.api;

import ma.dentalsoft.domain.agenda.*;
import ma.dentalsoft.domain.enums.StatutRdv;
import ma.dentalsoft.dto.agenda.request.*;
import ma.dentalsoft.dto.agenda.response.AgendaEntryDto;
import java.time.*;import java.util.List;

public interface AgendaController {
    List<Rdv> day(long medecinId, LocalDate date);
    List<Rdv> queue(long medecinId, LocalDate date);
    List<AgendaEntryDto> entries(LocalDateTime debut, LocalDateTime fin, Long medecinId, StatutRdv statut);
    List<AgendaEntryDto> queueEntries(LocalDateTime debut, LocalDateTime fin, Long medecinId);
    Rdv create(RdvRequest request);
    Rdv move(long id,RdvRequest request);
    void setStatus(long id,StatutRdv statut);
    List<Indisponibilite> unavailabilities(long doctor,LocalDateTime from,LocalDateTime to);
    Indisponibilite addUnavailability(IndisponibiliteRequest request);
    void cancelUnavailability(long id,long doctorId);
}
