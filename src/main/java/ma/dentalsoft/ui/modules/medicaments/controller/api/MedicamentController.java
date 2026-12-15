package ma.dentalsoft.ui.modules.medicaments.controller.api;

import ma.dentalsoft.domain.medicaments.Medicament;

import java.util.List;

public interface MedicamentController {
    List<Medicament> findAll();
    Medicament create(String nom, String forme, String principeActif);
    void update(Long id, String nom, String forme, String principeActif);
    void deactivate(Long id);
}
