package ma.dentalsoft.service.patient.api;
import ma.dentalsoft.domain.patient.DossierMedical;
import ma.dentalsoft.dto.patient.response.DossierMedicalDto;
public interface DossierMedicalService { DossierMedicalDto findByPatientId(long patientId); DossierMedical findEntityByPatientId(long patientId); }
