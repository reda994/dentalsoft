package ma.dentalsoft.domain.ordonnances;

import java.time.LocalDateTime;

public record Ordonnance(
        Long id,
        Long consultationId,
        LocalDateTime dateCreation,
        LocalDateTime dateEmission,
        OrdonnanceStatut statut
) {}
