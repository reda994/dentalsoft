package ma.dentalsoft.service.patient.api;
import ma.dentalsoft.domain.patient.Patient;
import ma.dentalsoft.dto.patient.request.*;
import ma.dentalsoft.dto.patient.response.*;
public interface PatientService {
    PatientDetailsDto findById(long id);
    Patient findNonArchivedById(long id);
    long dossierIdForPatient(long id);
    PatientPageDto search(String query, boolean includeArchived, int page, int pageSize, PatientSortField sort, SortDirection direction);
    PatientStatisticsDto statistics();
    PatientDetailsDto update(long id, PatientUpdateRequest request);
    void archive(long id);
    void unarchive(long id);
    DossierMedicalDto getDossier(long patientId);
}
