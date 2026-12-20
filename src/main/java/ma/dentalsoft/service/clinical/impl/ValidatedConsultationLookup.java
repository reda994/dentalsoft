package ma.dentalsoft.service.clinical.impl;

import ma.dentalsoft.service.clinical.api.ConsultationService;
import ma.dentalsoft.service.ordonnances.api.ConsultationLookup;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import java.util.List;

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

    @Override
    public List<ConsultationDTO> findValidatedForPatient(Long patientId) {
        return consultations.findValidatedByPatientId(patientId);
    }

    @Override
    public boolean belongsToPatientAndIsValidated(Long consultationId, Long patientId) {
        if (consultationId == null || patientId == null) return false;
        return consultations.findValidatedByPatientId(patientId).stream()
                .anyMatch(consultation -> consultationId.equals(consultation.idConsultation()));
    }
}
