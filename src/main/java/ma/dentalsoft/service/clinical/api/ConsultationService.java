package ma.dentalsoft.service.clinical.api;

import ma.dentalsoft.dto.clinical.ConsultationDTO;

import java.util.List;
import java.util.Optional;

public interface ConsultationService {
    ConsultationDTO create(ConsultationDTO consultation);
    boolean update(ConsultationDTO consultation);
    boolean validate(Long id);
    Optional<ConsultationDTO> findById(Long id);
    List<ConsultationDTO> findAll();
    List<ConsultationDTO> findValidated();
    List<ConsultationDTO> findValidatedByPatientId(Long patientId);
}
