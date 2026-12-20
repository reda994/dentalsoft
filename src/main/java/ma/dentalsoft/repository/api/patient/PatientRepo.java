package ma.dentalsoft.repository.api.patient;
import ma.dentalsoft.domain.patient.Patient;
import ma.dentalsoft.domain.patient.PatientStatistics;
import ma.dentalsoft.dto.patient.request.*;
import java.util.List;
public interface PatientRepo {
    Patient findById(long id);
    Patient findByIdAndNotArchived(long id);
    List<Patient> search(String query, boolean includeArchived, PatientSortField sort, SortDirection direction, int offset, int limit);
    long count(String query, boolean includeArchived);
    PatientStatistics statistics(java.time.LocalDate today);
    Patient insert(Patient patient);
    boolean update(Patient patient);
    boolean updateBloodGroup(long patientId, String bloodGroup);
    boolean setArchived(long id, boolean archived);
}
