package ma.dentalsoft.repository.api.clinical;

import ma.dentalsoft.domain.clinical.Acte;

import java.util.List;
import java.util.Optional;

public interface ActeRepo {
    Acte save(Acte acte);
    boolean update(Acte acte);
    Optional<Acte> findById(Long id);
    List<Acte> findAll();
    List<Acte> findActive();
    boolean deactivateById(Long id);
}
