package ma.dentalsoft.service.clinical.api;

import ma.dentalsoft.dto.clinical.ActeDTO;

import java.util.List;
import java.util.Optional;

public interface ActeService {
    ActeDTO create(ActeDTO acte);
    boolean update(ActeDTO acte);
    Optional<ActeDTO> findById(Long id);
    List<ActeDTO> findAll();
    List<ActeDTO> findActive();
    boolean deactivate(Long id);
}
