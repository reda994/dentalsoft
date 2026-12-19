package ma.dentalsoft.service.ordonnances.impl;

import ma.dentalsoft.service.ordonnances.api.ConsultationLookup;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import java.util.List;

/**
 * Adaptateur temporaire en attendant le service de consultations.
 * La clé étrangère MySQL reste la validation finale de l'identifiant.
 */
public class FakeConsultationLookup implements ConsultationLookup {
    @Override
    public boolean exists(Long consultationId) {
        return consultationId != null && consultationId > 0;
    }
    @Override public List<ConsultationDTO> findValidatedForPatient(Long patientId) { return List.of(); }
    @Override public boolean belongsToPatientAndIsValidated(Long consultationId, Long patientId) {
        return consultationId != null && consultationId > 0 && patientId != null && patientId > 0;
    }
}
