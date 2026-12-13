package ma.dentalsoft.dto.patient.request;
import ma.dentalsoft.domain.enums.Sexe;
import java.time.LocalDate;
public record PatientCreateRequest(String nom, String prenom, LocalDate dateNaissance, Sexe sexe, String cin, String passeport, String telephone, String email, String adresse, String profession, String groupeSanguin, String mutuelle, String numeroAssurance, String contactUrgenceNom, String contactUrgenceTelephone) {}
