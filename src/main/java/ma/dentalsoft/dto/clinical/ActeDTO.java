
package ma.dentalsoft.dto.clinical;

import java.math.BigDecimal;

public record ActeDTO(
        Long idActe,
        String libelle,
        String categorie,
        BigDecimal prixBase,
        boolean actif
) {
}
