package ma.dentalsoft.service.agenda.api;

import ma.dentalsoft.domain.agenda.Rdv;
import ma.dentalsoft.domain.agenda.Indisponibilite;
import ma.dentalsoft.domain.enums.StatutRdv;
import ma.dentalsoft.dto.agenda.request.RdvRequest;
import ma.dentalsoft.dto.agenda.request.IndisponibiliteRequest;
import ma.dentalsoft.dto.agenda.response.AgendaEntryDto;
import ma.dentalsoft.dto.agenda.response.DoctorAgendaOptionDto;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface AgendaService {
    List<Rdv> findByPeriod(long medecinId, LocalDateTime debut, LocalDateTime fin);
    List<Rdv> findToday(long medecinId, LocalDate date);
    List<Rdv> findQueue(long medecinId, LocalDate date);
    List<AgendaEntryDto> findAgendaEntries(LocalDateTime debut, LocalDateTime fin, Long medecinId, StatutRdv statut);
    List<AgendaEntryDto> searchAgendaEntries(LocalDateTime debut, LocalDateTime fin, Long medecinId,
                                              StatutRdv statut, String patientQuery);
    List<AgendaEntryDto> findAppointmentsAffectedByUnavailability(long medecinId, LocalDateTime debut,
                                                                   LocalDateTime fin);
    AgendaEntryDto findAgendaEntry(long id);
    List<DoctorAgendaOptionDto> activeDoctors();
    long activeDossierIdForPatient(long patientId);
    List<AgendaEntryDto> findQueueEntries(LocalDateTime debut, LocalDateTime fin, Long medecinId);
    Rdv findById(long id);
    Rdv create(RdvRequest request);
    Rdv reschedule(long id, RdvRequest request);
    void transition(long id, StatutRdv next);
    void startConsultation(long id);
    void markArrived(long id);
    List<Indisponibilite> findUnavailabilities(long medecinId, LocalDateTime debut, LocalDateTime fin);
    List<Indisponibilite> findAllUnavailabilities(long medecinId);
    Indisponibilite findUnavailability(long id, long medecinId);
    Indisponibilite createUnavailability(IndisponibiliteRequest request);
    Indisponibilite updateUnavailability(long id, IndisponibiliteRequest request);
    void cancelUnavailability(long id, long medecinId);
}
