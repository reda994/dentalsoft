package ma.dentalsoft.dto.agenda.response;

import ma.dentalsoft.domain.enums.StatutRdv;
import java.time.LocalDateTime;

public record AgendaEntryDto(Long id, Long dossierId, Long patientId, String patientNom, String patientPrenom,
                             Long medecinId, String medecinNom, String medecinPrenom,
                             LocalDateTime debut, LocalDateTime fin, String motif,
                             StatutRdv statut, LocalDateTime arriveeAt) { }
