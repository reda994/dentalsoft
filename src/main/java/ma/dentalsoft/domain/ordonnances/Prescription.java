package ma.dentalsoft.domain.ordonnances;

public record Prescription(
        Long id,
        Long ordonnanceId,
        Long medicamentId,
        String nomMedicamentSnapshot,
        int quantite,
        String frequence,
        int dureeJours
) {}
