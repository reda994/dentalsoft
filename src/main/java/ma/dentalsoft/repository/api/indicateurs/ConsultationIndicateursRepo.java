package ma.dentalsoft.repository.api.indicateurs;

import java.time.LocalDate;

public interface ConsultationIndicateursRepo {
    long countConsultationsValidees(LocalDate dateDebut, LocalDate dateFin);
}
