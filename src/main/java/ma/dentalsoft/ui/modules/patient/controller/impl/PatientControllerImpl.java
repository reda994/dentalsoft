package ma.dentalsoft.ui.modules.patient.controller.impl;

import ma.dentalsoft.dto.patient.request.PatientCreateRequest;
import ma.dentalsoft.dto.patient.request.AntecedentCatalogRequest;
import ma.dentalsoft.dto.patient.request.PatientUpdateRequest;
import ma.dentalsoft.dto.patient.request.PatientClinicalDataUpdateRequest;
import ma.dentalsoft.dto.patient.request.PatientSortField;
import ma.dentalsoft.dto.patient.request.SortDirection;
import ma.dentalsoft.dto.patient.response.PatientDetailsDto;
import ma.dentalsoft.dto.patient.response.PatientPageDto;
import ma.dentalsoft.dto.patient.response.PatientClinicalDataDto;
import ma.dentalsoft.dto.patient.response.PatientStatisticsDto;
import ma.dentalsoft.dto.patient.response.PatientMedicalHistoryItemDto;
import ma.dentalsoft.dto.patient.response.DossierMedicalDto;
import ma.dentalsoft.service.patient.api.PatientRegistrationService;
import ma.dentalsoft.service.patient.api.PatientService;
import ma.dentalsoft.service.patient.api.AntecedentService;
import ma.dentalsoft.service.patient.api.DossierMedicalService;
import ma.dentalsoft.domain.patient.Antecedent;
import ma.dentalsoft.domain.patient.DossierAntecedent;
import java.util.List;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;

public final class PatientControllerImpl implements PatientController {
    private final PatientService patients;
    private final PatientRegistrationService registration;
    private final AntecedentService antecedents;
    private final DossierMedicalService dossiers;
    public PatientControllerImpl(PatientService patients,PatientRegistrationService registration,AntecedentService antecedents,DossierMedicalService dossiers){this.patients=patients;this.registration=registration;this.antecedents=antecedents;this.dossiers=dossiers;}
    @Override public PatientPageDto search(String query,boolean archived,int page,int pageSize,PatientSortField sort,SortDirection direction){return patients.search(query,archived,page,pageSize,sort,direction);}
    @Override public PatientStatisticsDto statistics(){return patients.statistics();}
    @Override public DossierMedicalDto dossierReference(long patientId){return patients.getDossier(patientId);}
    @Override public PatientDetailsDto create(PatientCreateRequest request){return registration.register(request);}
    @Override public PatientDetailsDto findById(long patientId){return patients.findById(patientId);}
    @Override public long dossierIdForPatient(long patientId){return patients.dossierIdForPatient(patientId);}
    @Override public DossierMedicalDto getDossier(long patientId){return patients.getDossier(patientId);}
    @Override public PatientDetailsDto update(long patientId,PatientUpdateRequest request){return patients.update(patientId,request);}
    @Override public void archive(long patientId){patients.archive(patientId);}
    @Override public void unarchive(long patientId){patients.unarchive(patientId);}
    @Override public List<Antecedent> antecedentCatalog(){return antecedents.activeCatalog();}
    @Override public List<Antecedent> antecedentCatalogIncludingInactive(){return antecedents.catalogIncludingInactive();}
    @Override public Antecedent createAntecedentCatalogItem(AntecedentCatalogRequest request){return antecedents.createCatalogItem(request);}
    @Override public Antecedent updateAntecedentCatalogItem(long id,AntecedentCatalogRequest request){return antecedents.updateCatalogItem(id,request);}
    @Override public List<DossierAntecedent> patientAntecedents(long patientId,boolean includeInactive){return antecedents.forPatient(patientId,includeInactive);}
    @Override public void associateAntecedent(long patientId,long antecedentId,String risk,String comment){antecedents.associate(patientId,antecedentId,risk,comment);}
    @Override public void deactivateAntecedent(long patientId,long antecedentId){antecedents.deactivateAssociation(patientId,antecedentId);}
    @Override public void deactivateAntecedentCatalogItem(long antecedentId){antecedents.deactivateCatalogItem(antecedentId);}
    @Override public void setAntecedentCatalogItemActive(long id,boolean active){antecedents.setCatalogItemActive(id,active);}
    @Override public PatientClinicalDataDto patientClinicalData(long patientId){return dossiers.clinicalData(patientId);}
    @Override public PatientClinicalDataDto updatePatientClinicalData(long patientId,PatientClinicalDataUpdateRequest request){return dossiers.updateClinicalData(patientId,request);}
    @Override public List<PatientMedicalHistoryItemDto> medicalHistory(long patientId){return dossiers.medicalHistory(patientId);}
}
