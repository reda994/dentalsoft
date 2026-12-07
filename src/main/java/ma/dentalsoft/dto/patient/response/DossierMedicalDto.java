package ma.dentalsoft.dto.patient.response;
import java.time.LocalDateTime;
/** Métadonnées du dossier sans observations ni antécédents cliniques. */
public record DossierMedicalDto(Long id, String numero, Long patientId, LocalDateTime dateCreation, LocalDateTime dateDerniereMiseAJour) {}
