package ma.dentalsoft.domain.certificats;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public record Certificat(
        Long id,
        Long consultationId,
        String patientNomComplet,
        String medecinNomComplet,
        LocalDate dateDebut,
        LocalDate dateFin,
        String motif,
        LocalDateTime dateCreation,
        LocalDateTime dateEmission,
        CertificatStatut statut
) {
    public long dureeJours() {
        return ChronoUnit.DAYS.between(dateDebut, dateFin) + 1;
    }
}
