package ma.dentalsoft.service.indicateurs.api;

import java.time.LocalDate;

public interface ConsultationActivityService {
    long countConsultations(LocalDate dateDebut, LocalDate dateFin);
}
