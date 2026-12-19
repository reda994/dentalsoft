package ma.dentalsoft.ui.modules.medicaments.controller.impl;

import ma.dentalsoft.domain.medicaments.Medicament;
import ma.dentalsoft.service.medicaments.api.MedicamentService;
import ma.dentalsoft.ui.modules.medicaments.controller.api.MedicamentController;

import java.util.List;

public class MedicamentControllerImpl implements MedicamentController {
    private final MedicamentService medicamentService;

    public MedicamentControllerImpl(MedicamentService medicamentService) {
        this.medicamentService = medicamentService;
    }

    @Override public List<Medicament> findAll() { return medicamentService.findAll(); }
    @Override public Medicament create(String nom, String forme, String principeActif) {
        return medicamentService.create(nom, forme, principeActif);
    }
    @Override public void update(Long id, String nom, String forme, String principeActif) {
        medicamentService.update(id, nom, forme, principeActif);
    }
    @Override public void deactivate(Long id) { medicamentService.deactivate(id); }
}
