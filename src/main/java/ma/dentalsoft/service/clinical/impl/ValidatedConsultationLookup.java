package ma.dentalsoft.service.clinical.impl;

import ma.dentalsoft.service.clinical.api.ConsultationService;
import ma.dentalsoft.service.ordonnances.api.ConsultationLookup;

/** Adapte le contrat de consultation du module M5 aux consultations M4 validées. */
public final class ValidatedConsultationLookup implements ConsultationLookup {
    private final ConsultationService consultations;

    public ValidatedConsultationLookup(ConsultationService consultations) {
        if (consultations == null) throw new IllegalArgumentException("ConsultationService est obligatoire");
        this.consultations = consultations;
    }

    @Override
    public boolean exists(Long consultationId) {
        return consultationId != null && consultations.findById(consultationId)
                .filter(consultation -> "VALIDEE".equals(consultation.statut()))
                .isPresent();
    }
}
