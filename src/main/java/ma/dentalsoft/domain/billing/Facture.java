package ma.dentalsoft.domain.billing;

import java.math.BigDecimal;
import java.util.List;

public record Facture(long idConsultation, List<LigneFacture> lignes) {

    public Facture {
        if (idConsultation <= 0) {
            throw new IllegalArgumentException("L'identifiant de consultation est invalide.");
        }
        lignes = List.copyOf(lignes);
        if (lignes.isEmpty()) {
            throw new IllegalArgumentException("La facture doit contenir une intervention.");
        }
        if (calculerTotal(lignes).precision() > 12) {
            throw new IllegalArgumentException("Le total dépasse la capacité du schéma.");
        }
    }

    public BigDecimal total() {
        return calculerTotal(lignes);
    }

    private static BigDecimal calculerTotal(List<LigneFacture> lignes) {
        return lignes.stream()
                .map(LigneFacture::sousTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
