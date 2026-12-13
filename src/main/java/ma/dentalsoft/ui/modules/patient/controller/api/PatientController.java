package ma.dentalsoft.ui.modules.patient.controller.api;

import ma.dentalsoft.dto.patient.request.PatientCreateRequest;
import ma.dentalsoft.dto.patient.response.PatientDetailsDto;
import ma.dentalsoft.dto.patient.response.PatientPageDto;

public interface PatientController {
    PatientPageDto search(String query, boolean includeArchived, int page, int pageSize);
    PatientDetailsDto create(PatientCreateRequest request);
    void archive(long patientId);
    void unarchive(long patientId);
}
