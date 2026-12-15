package ma.dentalsoft.dto.patient.response;
import java.time.LocalDate;
public record PatientSummaryDto(Long id, String nom, String prenom, LocalDate dateNaissance, Integer age, String telephone, String email, boolean archive) {}
