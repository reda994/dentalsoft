package ma.dentalsoft.service.indicateurs.impl;

import ma.dentalsoft.service.indicateurs.api.ConsultationActivityService;

import java.time.LocalDate;
import java.util.Objects;
import java.util.function.ToLongBiFunction;

/** Implémentation temporaire de test à remplacer par ConsultationActivityServiceImpl en production. */
public class FakeConsultationActivityService implements ConsultationActivityService {
    private final ToLongBiFunction<LocalDate, LocalDate> consultations;

    public FakeConsultationActivityService(ToLongBiFunction<LocalDate, LocalDate> consultations) {
        this.consultations = Objects.requireNonNull(consultations);
    }

    @Override
    public long countConsultations(LocalDate dateDebut, LocalDate dateFin) {
        return consultations.applyAsLong(dateDebut, dateFin);
    }
}
