package ma.dentalsoft.repository.api.clinical;

import ma.dentalsoft.domain.clinical.Consultation;
import java.util.List;
import java.util.Optional;

public interface ConsultationRepo {
    Consultation save(Consultation consultation);
    boolean update(Consultation consultation);
    Optional<Consultation> findById(Long id);
    Optional<Long> findPatientIdByDossierId(Long idDossier);
    List<Consultation> findAll();
    List<Consultation> findValidated();
    List<Consultation> findValidatedByPatientId(long patientId);
    boolean validateById(Long id);
}
