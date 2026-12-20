package ma.dentalsoft.ui.modules.patient.controller.api;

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
import ma.dentalsoft.domain.patient.Antecedent;
import ma.dentalsoft.domain.patient.DossierAntecedent;
import java.util.List;

public interface PatientController {
    PatientPageDto search(String query, boolean includeArchived, int page, int pageSize, PatientSortField sort, SortDirection direction);
    PatientStatisticsDto statistics();
    DossierMedicalDto dossierReference(long patientId);
    PatientDetailsDto create(PatientCreateRequest request);
    PatientDetailsDto findById(long patientId);
    long dossierIdForPatient(long patientId);
    DossierMedicalDto getDossier(long patientId);
    PatientDetailsDto update(long patientId, PatientUpdateRequest request);
    void archive(long patientId);
    void unarchive(long patientId);
    List<Antecedent> antecedentCatalog();
    List<Antecedent> antecedentCatalogIncludingInactive();
    Antecedent createAntecedentCatalogItem(AntecedentCatalogRequest request);
    Antecedent updateAntecedentCatalogItem(long antecedentId, AntecedentCatalogRequest request);
    List<DossierAntecedent> patientAntecedents(long patientId, boolean includeInactive);
    void associateAntecedent(long patientId, long antecedentId, String risk, String comment);
    void deactivateAntecedent(long patientId, long antecedentId);
    void deactivateAntecedentCatalogItem(long antecedentId);
    void setAntecedentCatalogItemActive(long antecedentId, boolean active);
    PatientClinicalDataDto patientClinicalData(long patientId);
    PatientClinicalDataDto updatePatientClinicalData(long patientId, PatientClinicalDataUpdateRequest request);
    List<PatientMedicalHistoryItemDto> medicalHistory(long patientId);
}
