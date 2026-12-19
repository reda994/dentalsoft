package ma.dentalsoft.repository.api.patient;
import ma.dentalsoft.domain.patient.DossierMedical;
import ma.dentalsoft.domain.patient.PatientMedicalHistoryItem;
import java.util.List;
public interface DossierMedicalRepo {
    DossierMedical findByPatientId(long patientId);
    DossierMedical insert(long patientId, Long medecinCreateurId);
    default List<PatientMedicalHistoryItem> findHistoryByDossierId(long dossierId) { return List.of(); }
}
