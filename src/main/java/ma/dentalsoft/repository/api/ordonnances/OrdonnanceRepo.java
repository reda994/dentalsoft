package ma.dentalsoft.repository.api.ordonnances;

import ma.dentalsoft.domain.ordonnances.Ordonnance;
import ma.dentalsoft.domain.ordonnances.Prescription;

import java.time.LocalDateTime;
import java.util.List;

public interface OrdonnanceRepo {
    List<Ordonnance> findAll();
    Ordonnance findById(Long id);
    Ordonnance findByIdForUpdate(Long id);
    Ordonnance createDraft(Long consultationId);
    List<Prescription> findPrescriptions(Long ordonnanceId);
    boolean addPrescription(Long ordonnanceId, Prescription prescription);
    boolean removePrescription(Long ordonnanceId, Long prescriptionId);
    int freezePrescriptionNames(Long ordonnanceId);
    boolean markIssued(Long ordonnanceId, LocalDateTime dateEmission);
}
