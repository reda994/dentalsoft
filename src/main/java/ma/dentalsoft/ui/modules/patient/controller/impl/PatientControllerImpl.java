package ma.dentalsoft.ui.modules.patient.controller.impl;

import ma.dentalsoft.dto.patient.request.PatientCreateRequest;
import ma.dentalsoft.dto.patient.request.PatientSortField;
import ma.dentalsoft.dto.patient.request.SortDirection;
import ma.dentalsoft.dto.patient.response.PatientDetailsDto;
import ma.dentalsoft.dto.patient.response.PatientPageDto;
import ma.dentalsoft.service.patient.api.PatientRegistrationService;
import ma.dentalsoft.service.patient.api.PatientService;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;

public final class PatientControllerImpl implements PatientController {
    private final PatientService patients;
    private final PatientRegistrationService registration;
    public PatientControllerImpl(PatientService patients,PatientRegistrationService registration){this.patients=patients;this.registration=registration;}
    @Override public PatientPageDto search(String query,boolean archived,int page,int pageSize){return patients.search(query,archived,page,pageSize,PatientSortField.NOM,SortDirection.ASC);}
    @Override public PatientDetailsDto create(PatientCreateRequest request){return registration.register(request);}
    @Override public void archive(long patientId){patients.archive(patientId);}
    @Override public void unarchive(long patientId){patients.unarchive(patientId);}
}
