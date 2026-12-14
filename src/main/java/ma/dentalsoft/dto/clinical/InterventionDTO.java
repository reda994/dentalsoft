
package ma.dentalsoft.dto.clinical;

import java.math.BigDecimal;

public record InterventionDTO(
        Long idIntervention,
        Long idConsultation,
        Long idActe,
        String libelleActeSnapshot,
        String dent,
        int quantite,
        BigDecimal prixUnitaire
) {
}
