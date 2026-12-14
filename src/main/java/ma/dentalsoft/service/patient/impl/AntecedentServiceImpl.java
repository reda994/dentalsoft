package ma.dentalsoft.service.patient.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.patient.Antecedent;
import ma.dentalsoft.domain.patient.DossierAntecedent;
import ma.dentalsoft.domain.patient.DossierMedical;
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
        requireClinicalWrite();
        if (!antecedents.setCatalogActive(antecedentId, false)) {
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

    private static void requireClinicalRead() {
        if (!SessionManager.hasPrivilege("CLINICAL_READ")) throw new ServiceException("Accès refusé : privilège CLINICAL_READ requis");
    }

    private static void requireClinicalWrite() {
        if (!SessionManager.hasPrivilege("CLINICAL_WRITE")) throw new ServiceException("Accès refusé : privilège CLINICAL_WRITE requis");
    }
}
