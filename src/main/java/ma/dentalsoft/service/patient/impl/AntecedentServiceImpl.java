package ma.dentalsoft.service.patient.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.patient.Antecedent;
import ma.dentalsoft.domain.patient.DossierAntecedent;
import ma.dentalsoft.domain.patient.DossierMedical;
import ma.dentalsoft.dto.patient.request.AntecedentCatalogRequest;
import ma.dentalsoft.repository.api.patient.AntecedentRepo;
import ma.dentalsoft.repository.api.patient.DossierMedicalRepo;
import ma.dentalsoft.repository.api.patient.PatientRepo;
import ma.dentalsoft.service.patient.api.AntecedentService;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;

import java.util.List;
import java.util.Set;

public final class AntecedentServiceImpl implements AntecedentService {
    private static final Set<String> RISKS = Set.of("CRITIQUE", "ELEVEE", "MOYENNE", "FAIBLE");
    private static final Set<String> TYPES = Set.of("CONTRE_INDICATION", "ALLERGIE", "MALADIE_CHRONIQUE", "MALADIE_HEREDITAIRE", "TRAITEMENT_EN_COURS", "CHIRURGIE_ANTERIEURE", "HABITUDE_A_RISQUE", "AUTRE");
    private final AntecedentRepo antecedents;
    private final DossierMedicalRepo dossiers;
    private final PatientRepo patients;
    private final JdbcTransactionManager transactions;

    public AntecedentServiceImpl(AntecedentRepo antecedents, DossierMedicalRepo dossiers, PatientRepo patients, JdbcTransactionManager transactions) {
        this.antecedents = antecedents;
        this.dossiers = dossiers;
        this.patients = patients;
        this.transactions = transactions;
    }

    @Override public List<Antecedent> activeCatalog() {
        requireClinicalRead();
        return antecedents.findActiveCatalog();
    }

    @Override public List<Antecedent> catalogIncludingInactive() {
        requireClinicalRead();
        return antecedents.findCatalogIncludingInactive();
    }

    @Override public Antecedent createCatalogItem(AntecedentCatalogRequest request) {
        requireClinicalWrite();
        return antecedents.saveCatalog(catalogEntry(null, request));
    }

    @Override public Antecedent updateCatalogItem(long antecedentId, AntecedentCatalogRequest request) {
        requireClinicalWrite();
        if (antecedents.findCatalogIncludingInactive().stream().noneMatch(a -> a.id() == antecedentId))
            throw new ServiceException("Antécédent introuvable");
        return antecedents.saveCatalog(catalogEntry(antecedentId, request));
    }

    @Override public List<DossierAntecedent> forPatient(long patientId, boolean includeInactive) {
        requireClinicalRead();
        DossierMedical dossier = requireDossier(patientId);
        return antecedents.findForDossier(dossier.id(), includeInactive);
    }

    @Override public void associate(long patientId, long antecedentId, String risk, String comment) {
        requireClinicalWrite();
        transactions.execute(() -> {
            String normalizedRisk = risk == null ? null : risk.trim().toUpperCase();
            if (!RISKS.contains(normalizedRisk)) throw new ServiceException("Niveau de risque invalide");
            if (comment != null && comment.length() > 500) throw new ServiceException("Le commentaire ne peut pas dépasser 500 caractères");
            requireWritablePatient(patientId);
            if (!antecedents.isActiveCatalogItem(antecedentId)) throw new ServiceException("Antécédent introuvable ou inactif");
            DossierMedical dossier = requireDossier(patientId);
            String cleanedComment = comment == null || comment.isBlank() ? null : comment.trim();
            antecedents.associate(new DossierAntecedent(dossier.id(), antecedentId, normalizedRisk, cleanedComment, true, null));
            return null;
        });
    }

    @Override public void deactivateAssociation(long patientId, long antecedentId) {
        requireClinicalWrite();
        requireWritablePatient(patientId);
        DossierMedical dossier = requireDossier(patientId);
        if (!antecedents.setAssociationActive(dossier.id(), antecedentId, false)) {
            throw new ServiceException("Association introuvable ou déjà inactive");
        }
    }

    @Override public void deactivateCatalogItem(long antecedentId) {
        setCatalogItemActive(antecedentId, false);
    }

    @Override public void setCatalogItemActive(long antecedentId, boolean active) {
        requireClinicalWrite();
        if (!antecedents.setCatalogActive(antecedentId, active)) {
            throw new ServiceException("Antécédent introuvable ou déjà inactif");
        }
    }

    private DossierMedical requireDossier(long patientId) {
        DossierMedical dossier = dossiers.findByPatientId(patientId);
        if (dossier == null) throw new ServiceException("Dossier médical introuvable");
        return dossier;
    }

    private void requireWritablePatient(long patientId) {
        if (patients.findByIdAndNotArchived(patientId) == null) throw new ServiceException("Patient introuvable ou archivé");
    }

    private static Antecedent catalogEntry(Long id, AntecedentCatalogRequest request) {
        if (request == null) throw new ServiceException("Les informations de l’antécédent sont obligatoires");
        String code = request.code() == null ? "" : request.code().trim().toUpperCase();
        String type = request.type() == null ? "" : request.type().trim().toUpperCase();
        String label = request.libelle() == null ? "" : request.libelle().trim();
        String priority = request.priorite() == null ? "" : request.priorite().trim().toUpperCase();
        String description = request.description() == null || request.description().isBlank() ? null : request.description().trim();
        if (!code.matches("[A-Z0-9_-]{2,80}")) throw new ServiceException("Le code doit contenir 2 à 80 lettres, chiffres, tirets ou underscores");
        if (!TYPES.contains(type)) throw new ServiceException("Type d’antécédent invalide");
        if (label.isBlank() || label.length() > 200) throw new ServiceException("Le libellé est obligatoire et limité à 200 caractères");
        if (description != null && description.length() > 500) throw new ServiceException("La description est limitée à 500 caractères");
        if (!RISKS.contains(priority)) throw new ServiceException("Priorité invalide");
        return new Antecedent(id, code, type, label, description, priority, true);
    }

    private static void requireClinicalRead() {
        if (!SessionManager.hasPrivilege("CLINICAL_READ")) throw new ServiceException("Accès refusé : privilège CLINICAL_READ requis");
    }

    private static void requireClinicalWrite() {
        if (!SessionManager.hasPrivilege("CLINICAL_WRITE")) throw new ServiceException("Accès refusé : privilège CLINICAL_WRITE requis");
    }
}
