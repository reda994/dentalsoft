package ma.dentalsoft.domain.patient;
import java.time.LocalDateTime;
public record DossierMedical(Long id, String numero, Long patientId, Long medecinCreateurId, LocalDateTime dateCreation, LocalDateTime dateDerniereMiseAJour) {}
