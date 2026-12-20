package ma.dentalsoft.domain.medicaments;

public record Medicament(
        Long id,
        String nom,
        String forme,
        String principeActif,
        boolean actif
) {}
