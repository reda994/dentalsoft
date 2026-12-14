package ma.dentalsoft.repository.api.patient;
import ma.dentalsoft.domain.patient.DossierMedical;
public interface DossierMedicalRepo { DossierMedical findByPatientId(long patientId); DossierMedical insert(long patientId, Long medecinCreateurId); }
