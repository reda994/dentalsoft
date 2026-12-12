package ma.dentalsoft.service.medicaments.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.medicaments.Medicament;
import ma.dentalsoft.repository.api.medicaments.MedicamentRepo;
import ma.dentalsoft.service.medicaments.api.MedicamentService;
import ma.dentalsoft.service.shared.ServiceException;

import java.util.List;

public class MedicamentServiceImpl implements MedicamentService {
    private final MedicamentRepo medicamentRepo;

    public MedicamentServiceImpl(MedicamentRepo medicamentRepo) {
        this.medicamentRepo = medicamentRepo;
    }

    @Override
    public List<Medicament> findAll() {
        requireDoctor();
        return medicamentRepo.findAll();
    }

    @Override
    public Medicament create(String nom, String forme, String principeActif) {
        requireDoctor();
        return medicamentRepo.save(validated(null, nom, forme, principeActif));
    }

    @Override
    public void update(Long id, String nom, String forme, String principeActif) {
        requireDoctor();
        if (id == null || !medicamentRepo.update(validated(id, nom, forme, principeActif))) {
            throw new ServiceException("Le médicament est introuvable ou déjà désactivé");
        }
    }

    @Override
    public void deactivate(Long id) {
        requireDoctor();
        if (id == null || !medicamentRepo.deactivate(id)) {
            throw new ServiceException("Le médicament est introuvable ou déjà désactivé");
        }
    }

    private Medicament validated(Long id, String nom, String forme, String principeActif) {
        String cleanName = clean(nom);
        String cleanForm = clean(forme);
        String cleanActive = clean(principeActif);
        if (cleanName == null) throw new ServiceException("Le nom du médicament est obligatoire");
        if (cleanForm == null) throw new ServiceException("La forme du médicament est obligatoire");
        if (cleanActive == null) throw new ServiceException("Le principe actif est obligatoire");
        return new Medicament(id, cleanName, cleanForm, cleanActive, true);
    }

    private void requireDoctor() {
        var principal = SessionManager.getSession();
        if (principal == null || principal.role() != RoleType.MEDECIN
                || principal.privileges() == null || !principal.privileges().contains("CLINICAL_WRITE")) {
            throw new ServiceException("Cette action est réservée au médecin");
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
