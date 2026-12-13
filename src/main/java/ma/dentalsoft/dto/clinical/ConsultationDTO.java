
package ma.dentalsoft.dto.clinical;

import java.time.LocalDateTime;

public record ConsultationDTO(
        Long idConsultation,
        Long idDossier,
        Long idMedecin,
        Long idRdv,
        LocalDateTime dateConsultation,
        String observation,
        String statut
) {
}
