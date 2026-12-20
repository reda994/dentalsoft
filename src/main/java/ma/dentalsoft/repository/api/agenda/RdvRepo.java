package ma.dentalsoft.repository.api.agenda;

import ma.dentalsoft.domain.agenda.Rdv;
import ma.dentalsoft.domain.enums.StatutRdv;
import ma.dentalsoft.dto.agenda.response.AgendaEntryDto;
import ma.dentalsoft.dto.agenda.response.DoctorAgendaOptionDto;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RdvRepo {
    Optional<Rdv> findById(long id);
    Optional<Rdv> findByIdForUpdate(long id);
    List<Rdv> findByPeriod(long medecinId, LocalDateTime debut, LocalDateTime fin);
    List<Rdv> findQueue(long medecinId, LocalDateTime debut, LocalDateTime fin);
    List<AgendaEntryDto> findAgendaEntries(LocalDateTime debut, LocalDateTime fin, Long medecinId, StatutRdv statut);
    List<AgendaEntryDto> searchAgendaEntries(LocalDateTime debut, LocalDateTime fin, Long medecinId,
                                              StatutRdv statut, String patientQuery);
    List<AgendaEntryDto> findAffectedAgendaEntries(long medecinId, LocalDateTime debut, LocalDateTime fin);
    Optional<AgendaEntryDto> findAgendaEntryById(long id);
    List<DoctorAgendaOptionDto> findActiveDoctors();
    Optional<Long> findActiveDossierIdByPatient(long patientId);
    List<AgendaEntryDto> findQueueEntries(LocalDateTime debut, LocalDateTime fin, Long medecinId);
    boolean hasOverlap(long medecinId, LocalDateTime debut, LocalDateTime fin, Long excludedId);
    boolean dossierHasOverlap(long dossierId, LocalDateTime debut, LocalDateTime fin, Long excludedId);
    boolean overlapsUnavailability(long medecinId, LocalDateTime debut, LocalDateTime fin);
    boolean dossierExistsAndPatientActive(long dossierId);
    boolean doctorActive(long medecinId);
    Rdv save(Rdv rdv);
    boolean update(Rdv rdv);
    boolean updateStatus(long id, StatutRdv status, LocalDateTime arrivedAt);
    void lockDoctor(long medecinId);
}
