package ma.dentalsoft.service.patient.api;
import ma.dentalsoft.domain.patient.DossierMedical;
import ma.dentalsoft.dto.patient.response.DossierMedicalDto;
import ma.dentalsoft.dto.patient.request.PatientClinicalDataUpdateRequest;
import ma.dentalsoft.dto.patient.response.PatientClinicalDataDto;
import ma.dentalsoft.dto.patient.response.PatientMedicalHistoryItemDto;
import java.util.List;
public interface DossierMedicalService {
    DossierMedicalDto findByPatientId(long patientId);
    DossierMedical findEntityByPatientId(long patientId);
    PatientClinicalDataDto clinicalData(long patientId);
    PatientClinicalDataDto updateClinicalData(long patientId, PatientClinicalDataUpdateRequest request);
    List<PatientMedicalHistoryItemDto> medicalHistory(long patientId);
}
