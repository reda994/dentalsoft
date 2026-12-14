package ma.dentalsoft.service.patient.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.patient.DossierMedical;
import ma.dentalsoft.dto.patient.response.DossierMedicalDto;
import ma.dentalsoft.repository.api.patient.DossierMedicalRepo;
import ma.dentalsoft.repository.api.patient.PatientRepo;
import ma.dentalsoft.dto.patient.request.PatientClinicalDataUpdateRequest;
import ma.dentalsoft.dto.patient.response.PatientClinicalDataDto;
import ma.dentalsoft.service.patient.api.DossierMedicalService;
import ma.dentalsoft.service.shared.exception.ServiceException;

public final class DossierMedicalServiceImpl implements DossierMedicalService {
    private final DossierMedicalRepo dossiers;
    private final PatientRepo patients;
    public DossierMedicalServiceImpl(DossierMedicalRepo dossiers, PatientRepo patients) { this.dossiers=dossiers; this.patients=patients; }
    @Override public DossierMedicalDto findByPatientId(long patientId) {
        requireClinicalRead(); DossierMedical d=findEntityByPatientId(patientId);
        return new DossierMedicalDto(d.id(),d.numero(),d.patientId(),d.dateCreation(),d.dateDerniereMiseAJour());
    }
    @Override public DossierMedical findEntityByPatientId(long patientId) {
        requireClinicalRead(); DossierMedical d=dossiers.findByPatientId(patientId); if(d==null)throw new ServiceException("Dossier médical introuvable"); return d;
    }
    @Override public PatientClinicalDataDto clinicalData(long patientId) {
        requireClinicalRead();
        DossierMedical dossier=findEntityByPatientId(patientId);
        var patient=patients.findById(patientId);
        if(patient==null)throw new ServiceException("Patient introuvable");
        return new PatientClinicalDataDto(patientId,dossier.id(),patient.groupeSanguin());
    }
    @Override public PatientClinicalDataDto updateClinicalData(long patientId, PatientClinicalDataUpdateRequest request) {
        if(!SessionManager.hasPrivilege("CLINICAL_WRITE"))throw new ServiceException("Accès refusé : privilège CLINICAL_WRITE requis");
        if(request==null||request.groupeSanguin()==null)throw new ServiceException("Le groupe sanguin est obligatoire");
        String blood=request.groupeSanguin().trim().toUpperCase();
        if(!java.util.Set.of("A_POSITIF","A_NEGATIF","B_POSITIF","B_NEGATIF","AB_POSITIF","AB_NEGATIF","O_POSITIF","O_NEGATIF","INCONNU").contains(blood))throw new ServiceException("Groupe sanguin invalide");
        DossierMedical dossier=findEntityByPatientId(patientId);
        if(!patients.updateBloodGroup(patientId,blood))throw new ServiceException("Patient introuvable ou archivé");
        return new PatientClinicalDataDto(patientId,dossier.id(),blood);
    }
    private static void requireClinicalRead(){if(!SessionManager.hasPrivilege("CLINICAL_READ"))throw new ServiceException("Accès refusé : privilège CLINICAL_READ requis");}
}
