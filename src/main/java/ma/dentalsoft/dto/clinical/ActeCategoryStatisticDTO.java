package ma.dentalsoft.dto.clinical;

import java.math.BigDecimal;

/** Indicateurs d'interventions regroupés par catégorie d'acte. */
public record ActeCategoryStatisticDTO(
        String categorie,
        long nombreInterventions,
        long quantiteTotale,
        BigDecimal montantTotal
) {
    public ActeCategoryStatisticDTO {
        if (categorie == null || categorie.isBlank()) throw new IllegalArgumentException("La catégorie est obligatoire");
        if (nombreInterventions < 0 || quantiteTotale < 0) throw new IllegalArgumentException("Les compteurs doivent être positifs ou nuls");
        if (montantTotal == null || montantTotal.signum() < 0) throw new IllegalArgumentException("Le montant doit être positif ou nul");
    }
}
