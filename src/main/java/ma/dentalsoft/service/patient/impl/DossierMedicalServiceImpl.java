package ma.dentalsoft.service.patient.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.patient.DossierMedical;
import ma.dentalsoft.dto.patient.response.DossierMedicalDto;
import ma.dentalsoft.repository.api.patient.DossierMedicalRepo;
import ma.dentalsoft.service.patient.api.DossierMedicalService;
import ma.dentalsoft.service.shared.exception.ServiceException;

public final class DossierMedicalServiceImpl implements DossierMedicalService {
    private final DossierMedicalRepo dossiers;
    public DossierMedicalServiceImpl(DossierMedicalRepo dossiers) { this.dossiers=dossiers; }
    @Override public DossierMedicalDto findByPatientId(long patientId) {
        requireClinicalRead(); DossierMedical d=findEntityByPatientId(patientId);
        return new DossierMedicalDto(d.id(),d.numero(),d.patientId(),d.dateCreation(),d.dateDerniereMiseAJour());
    }
    @Override public DossierMedical findEntityByPatientId(long patientId) {
        requireClinicalRead(); DossierMedical d=dossiers.findByPatientId(patientId); if(d==null)throw new ServiceException("Dossier médical introuvable"); return d;
    }
    private static void requireClinicalRead(){if(!SessionManager.hasPrivilege("CLINICAL_READ"))throw new ServiceException("Accès refusé : privilège CLINICAL_READ requis");}
}
