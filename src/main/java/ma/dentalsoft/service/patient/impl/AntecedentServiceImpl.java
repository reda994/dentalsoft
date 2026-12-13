package ma.dentalsoft.service.patient.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.patient.Antecedent;
import ma.dentalsoft.domain.patient.DossierAntecedent;
import ma.dentalsoft.repository.api.patient.AntecedentRepo;
import ma.dentalsoft.repository.api.patient.DossierMedicalRepo;
import ma.dentalsoft.service.patient.api.AntecedentService;
import ma.dentalsoft.service.shared.exception.ServiceException;
import java.util.List;
import java.util.Set;

public final class AntecedentServiceImpl implements AntecedentService {
    private static final Set<String> RISKS=Set.of("CRITIQUE","ELEVEE","MOYENNE","FAIBLE");
    private final AntecedentRepo antecedents;
    private final DossierMedicalRepo dossiers;
    public AntecedentServiceImpl(AntecedentRepo antecedents,DossierMedicalRepo dossiers){this.antecedents=antecedents;this.dossiers=dossiers;}
    @Override public List<Antecedent> activeCatalog(){requireClinicalRead();return antecedents.findActiveCatalog();}
    @Override public List<DossierAntecedent> forPatient(long patientId,boolean includeInactive){requireClinicalRead();var d=requireDossier(patientId);return antecedents.findForDossier(d.id(),includeInactive);}
    @Override public void associate(long patientId,long antecedentId,String risk,String comment){requireClinicalWrite();if(risk==null||!RISKS.contains(risk.trim().toUpperCase()))throw new ServiceException("Niveau de risque invalide");if(comment!=null&&comment.length()>500)throw new ServiceException("Le commentaire ne peut pas dépasser 500 caractères");var d=requireDossier(patientId);antecedents.associate(new DossierAntecedent(d.id(),antecedentId,risk.trim().toUpperCase(),comment==null||comment.isBlank()?null:comment.trim(),true,null));}
    @Override public void deactivateAssociation(long patientId,long antecedentId){requireClinicalWrite();var d=requireDossier(patientId);if(!antecedents.setAssociationActive(d.id(),antecedentId,false))throw new ServiceException("Association introuvable ou déjà inactive");}
    @Override public void deactivateCatalogItem(long antecedentId){requireClinicalWrite();if(!antecedents.setCatalogActive(antecedentId,false))throw new ServiceException("Antécédent introuvable ou déjà inactif");}
    private ma.dentalsoft.domain.patient.DossierMedical requireDossier(long patientId){var d=dossiers.findByPatientId(patientId);if(d==null)throw new ServiceException("Dossier médical introuvable");return d;}
    private static void requireClinicalRead(){if(!SessionManager.hasPrivilege("CLINICAL_READ"))throw new ServiceException("Accès refusé : privilège CLINICAL_READ requis");}
    private static void requireClinicalWrite(){if(!SessionManager.hasPrivilege("CLINICAL_WRITE"))throw new ServiceException("Accès refusé : privilège CLINICAL_WRITE requis");}
}
