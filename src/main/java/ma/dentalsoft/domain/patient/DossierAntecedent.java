package ma.dentalsoft.domain.patient;
import java.time.LocalDateTime;
public record DossierAntecedent(Long dossierId, Long antecedentId, String niveauRisque, String commentaire, boolean actif, LocalDateTime dateAssociation) {}
