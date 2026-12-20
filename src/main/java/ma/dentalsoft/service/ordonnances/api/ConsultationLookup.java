package ma.dentalsoft.service.ordonnances.api;

import ma.dentalsoft.dto.clinical.ConsultationDTO;
import java.util.List;

public interface ConsultationLookup {
    boolean exists(Long consultationId);
    default List<ConsultationDTO> findValidatedForPatient(Long patientId) { return List.of(); }
    default boolean belongsToPatientAndIsValidated(Long consultationId, Long patientId) { return false; }
}
