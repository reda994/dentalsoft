package ma.dentalsoft.service.indicateurs.impl;

import ma.dentalsoft.repository.api.indicateurs.ConsultationIndicateursRepo;
import ma.dentalsoft.service.indicateurs.api.ConsultationActivityService;

import java.time.LocalDate;

public class ConsultationActivityServiceImpl implements ConsultationActivityService {
    private final ConsultationIndicateursRepo consultationIndicateursRepo;

    public ConsultationActivityServiceImpl(ConsultationIndicateursRepo consultationIndicateursRepo) {
        this.consultationIndicateursRepo = consultationIndicateursRepo;
    }

    @Override
    public long countConsultations(LocalDate dateDebut, LocalDate dateFin) {
        return consultationIndicateursRepo.countConsultationsValidees(dateDebut, dateFin);
    }
}
