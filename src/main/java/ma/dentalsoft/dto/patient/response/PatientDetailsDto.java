package ma.dentalsoft.dto.patient.response;
import ma.dentalsoft.domain.enums.Sexe;
import java.time.LocalDate;
import java.time.LocalDateTime;
/** Projection strictement administrative : aucun champ clinique. */
public record PatientDetailsDto(Long id, String nom, String prenom, LocalDate dateNaissance, Integer age, Sexe sexe, String cin, String passeport, String telephone, String email, String adresse, String profession, String groupeSanguin, String mutuelle, String numeroAssurance, String contactUrgenceNom, String contactUrgenceTelephone, boolean archive, LocalDateTime createdAt) {}
