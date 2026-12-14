package ma.dentalsoft.service.patient.api;
import ma.dentalsoft.dto.patient.request.PatientCreateRequest;
import ma.dentalsoft.dto.patient.response.PatientDetailsDto;
public interface PatientRegistrationService { PatientDetailsDto register(PatientCreateRequest request); }
