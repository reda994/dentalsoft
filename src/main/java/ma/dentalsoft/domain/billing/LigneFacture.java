package ma.dentalsoft.domain.billing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record LigneFacture(String libelle, int quantite, BigDecimal prixUnitaire) {

    public LigneFacture {
        if (libelle == null || libelle.isBlank() || libelle.length() > 200) {
            throw new IllegalArgumentException("Le libellé de l'intervention est invalide.");
        }
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité doit être positive.");
        }
        Objects.requireNonNull(prixUnitaire, "prixUnitaire");
        if (prixUnitaire.signum() < 0) {
            throw new IllegalArgumentException("Le prix unitaire doit être positif ou nul.");
        }
        prixUnitaire = prixUnitaire.setScale(2, RoundingMode.UNNECESSARY);
        if (prixUnitaire.precision() > 12) {
            throw new IllegalArgumentException("Le prix unitaire dépasse la capacité du schéma.");
        }
    }

    public BigDecimal sousTotal() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }
}
