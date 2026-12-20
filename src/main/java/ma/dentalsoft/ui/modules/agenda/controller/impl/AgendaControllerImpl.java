package ma.dentalsoft.ui.modules.agenda.controller.impl;

import ma.dentalsoft.domain.agenda.*;import ma.dentalsoft.domain.enums.StatutRdv;import ma.dentalsoft.dto.agenda.request.*;
import ma.dentalsoft.dto.agenda.response.AgendaEntryDto;
import ma.dentalsoft.dto.agenda.response.DoctorAgendaOptionDto;
import ma.dentalsoft.service.agenda.api.AgendaService;import ma.dentalsoft.ui.modules.agenda.controller.api.AgendaController;
import java.time.*;import java.util.List;import java.util.Objects;

public class AgendaControllerImpl implements AgendaController {
    private final AgendaService service;
    public AgendaControllerImpl(AgendaService service){this.service=Objects.requireNonNull(service);}
    public List<Rdv> day(long id,LocalDate date){return service.findToday(id,date);}
    public List<Rdv> queue(long id,LocalDate date){return service.findQueue(id,date);}
    public List<AgendaEntryDto> entries(LocalDateTime from,LocalDateTime to,Long doctor,StatutRdv status){return service.findAgendaEntries(from,to,doctor,status);}
    public List<AgendaEntryDto> search(LocalDateTime from,LocalDateTime to,Long doctor,StatutRdv status,String patientQuery){return service.searchAgendaEntries(from,to,doctor,status,patientQuery);}
    public List<AgendaEntryDto> affectedAppointments(long doctor,LocalDateTime from,LocalDateTime to){return service.findAppointmentsAffectedByUnavailability(doctor,from,to);}
    public AgendaEntryDto appointment(long id){return service.findAgendaEntry(id);}
    public List<DoctorAgendaOptionDto> activeDoctors(){return service.activeDoctors();}
    public long activeDossierIdForPatient(long patientId){return service.activeDossierIdForPatient(patientId);}
    public List<AgendaEntryDto> queueEntries(LocalDateTime from,LocalDateTime to,Long doctor){return service.findQueueEntries(from,to,doctor);}
    public Rdv create(RdvRequest r){return service.create(r);}
    public Rdv move(long id,RdvRequest r){return service.reschedule(id,r);}
    public void setStatus(long id,StatutRdv status){service.transition(id,status);}
    public List<Indisponibilite> unavailabilities(long id,LocalDateTime from,LocalDateTime to){return service.findUnavailabilities(id,from,to);}
    public List<Indisponibilite> allUnavailabilities(long id){return service.findAllUnavailabilities(id);}
    public Indisponibilite unavailability(long id,long doctor){return service.findUnavailability(id,doctor);}
    public Indisponibilite addUnavailability(IndisponibiliteRequest r){return service.createUnavailability(r);}
    public Indisponibilite updateUnavailability(long id,IndisponibiliteRequest r){return service.updateUnavailability(id,r);}
    public void cancelUnavailability(long id,long doctor){service.cancelUnavailability(id,doctor);}
}
