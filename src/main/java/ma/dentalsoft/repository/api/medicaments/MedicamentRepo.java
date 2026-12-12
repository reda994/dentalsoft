package ma.dentalsoft.repository.api.medicaments;

import ma.dentalsoft.domain.medicaments.Medicament;

import java.util.List;

public interface MedicamentRepo {
    List<Medicament> findAll();
    Medicament save(Medicament medicament);
    boolean update(Medicament medicament);
    boolean deactivate(Long id);
}
