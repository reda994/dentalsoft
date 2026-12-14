package ma.dentalsoft.repository.api.certificats;

import ma.dentalsoft.domain.certificats.Certificat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface CertificatRepo {
    List<Certificat> findAll();
    Certificat findById(Long id);
    Certificat createDraft(Long consultationId, LocalDate dateDebut, LocalDate dateFin, String motif);
    boolean updateDraft(Long id, LocalDate dateDebut, LocalDate dateFin, String motif);
    boolean markIssued(Long id, LocalDateTime dateEmission);
}
