package ma.dentalsoft.service.agenda.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.agenda.*;
import ma.dentalsoft.domain.enums.StatutRdv;
import ma.dentalsoft.dto.agenda.request.*;
import ma.dentalsoft.dto.agenda.response.AgendaEntryDto;
import ma.dentalsoft.dto.agenda.response.DoctorAgendaOptionDto;
import ma.dentalsoft.repository.api.agenda.*;
import ma.dentalsoft.service.agenda.api.AgendaService;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import java.time.*;import java.util.*;

public class AgendaServiceImpl implements AgendaService {
    private final RdvRepo rdvs; private final IndisponibiliteRepo indispos; private final JdbcTransactionManager tx;
    public AgendaServiceImpl(RdvRepo rdvs,IndisponibiliteRepo indispos,JdbcTransactionManager tx){this.rdvs=Objects.requireNonNull(rdvs);this.indispos=Objects.requireNonNull(indispos);this.tx=Objects.requireNonNull(tx);}
    private boolean hasRole(ma.dentalsoft.domain.enums.RoleType role){
        var principal=SessionManager.getSession();
        return principal!=null&&(principal.role()==role||principal.roles()!=null&&principal.roles().contains(role));
    }
    private void authorize(){
        if(!SessionManager.hasPrivilege("AGENDA_MANAGE")
                ||(!hasRole(ma.dentalsoft.domain.enums.RoleType.MEDECIN)&&!hasRole(ma.dentalsoft.domain.enums.RoleType.SECRETAIRE)))
            throw new ServiceException("Accès agenda refusé.");
    }
    private void authorizeDoctorOnly(){authorize();if(!hasRole(ma.dentalsoft.domain.enums.RoleType.MEDECIN))throw new ServiceException("Seul un médecin peut gérer ses indisponibilités.");}
    private long requireOwnDoctor(long doctorId){
        var principal=SessionManager.getSession();
        if(!hasRole(ma.dentalsoft.domain.enums.RoleType.MEDECIN)||principal==null||!Objects.equals(principal.id(),doctorId))
            throw new ServiceException("Un médecin ne peut gérer que ses propres indisponibilités.");
        return doctorId;
    }
    private void requireAppointmentDoctor(long doctorId){
        var principal=SessionManager.getSession();
        if(hasRole(ma.dentalsoft.domain.enums.RoleType.MEDECIN)
                &&!hasRole(ma.dentalsoft.domain.enums.RoleType.SECRETAIRE)
                &&(principal==null||!Objects.equals(principal.id(),doctorId)))
            throw new ServiceException("Un médecin ne peut gérer que ses propres rendez-vous.");
    }
    private void range(LocalDateTime a,LocalDateTime b){if(a==null||b==null||!b.isAfter(a))throw new ServiceException("La fin doit être postérieure au début.");}
    private void validBooking(RdvRequest r){if(r==null||r.dossierId()==null||r.dossierId()<=0||r.medecinId()==null||r.medecinId()<=0)throw new ServiceException("Sélectionnez un patient avec dossier médical et un médecin.");range(r.debut(),r.fin());if(r.debut().isBefore(LocalDateTime.now()))throw new ServiceException("Le rendez-vous doit commencer dans le futur.");if(r.motif()!=null&&r.motif().length()>500)throw new ServiceException("Le motif ne peut pas dépasser 500 caractères.");if(!rdvs.doctorActive(r.medecinId()))throw new ServiceException("Le médecin est inactif ou introuvable.");if(!rdvs.dossierExistsAndPatientActive(r.dossierId()))throw new ServiceException("Patient introuvable ou archivé.");}
    @Override public List<Rdv> findByPeriod(long doctor,LocalDateTime start,LocalDateTime end){authorize();range(start,end);Long scoped=authorizedDoctorFilter(doctor);return rdvs.findByPeriod(scoped,start,end);}
    @Override public List<Rdv> findToday(long doctor,LocalDate date){authorize();if(date==null)throw new ServiceException("Date obligatoire.");Long scoped=authorizedDoctorFilter(doctor);return rdvs.findByPeriod(scoped,date.atStartOfDay(),date.plusDays(1).atStartOfDay());}
    @Override public List<Rdv> findQueue(long doctor,LocalDate date){authorize();if(date==null)throw new ServiceException("Date obligatoire.");Long scoped=authorizedDoctorFilter(doctor);return rdvs.findQueue(scoped,date.atStartOfDay(),date.plusDays(1).atStartOfDay());}
    private Long authorizedDoctorFilter(Long doctorId){
        var principal=SessionManager.getSession();
        boolean secretary=hasRole(ma.dentalsoft.domain.enums.RoleType.SECRETAIRE);
        boolean doctor=hasRole(ma.dentalsoft.domain.enums.RoleType.MEDECIN);
        if(!secretary&&doctor){
            if(doctorId!=null&&!doctorId.equals(principal.id()))throw new ServiceException("Un médecin ne peut consulter que son propre agenda.");
            return principal.id();
        }
        return doctorId;
    }
    @Override public List<AgendaEntryDto> findAgendaEntries(LocalDateTime start,LocalDateTime end,Long doctorId,StatutRdv status){authorize();range(start,end);return rdvs.findAgendaEntries(start,end,authorizedDoctorFilter(doctorId),status);}
    @Override public List<AgendaEntryDto> searchAgendaEntries(LocalDateTime start,LocalDateTime end,Long doctorId,StatutRdv status,String patientQuery){
        authorize();range(start,end);
        if(patientQuery!=null&&patientQuery.trim().length()>100)throw new ServiceException("La recherche patient ne peut pas dépasser 100 caractères.");
        return rdvs.searchAgendaEntries(start,end,authorizedDoctorFilter(doctorId),status,patientQuery);
    }
    @Override public List<AgendaEntryDto> findAppointmentsAffectedByUnavailability(long doctor,LocalDateTime start,LocalDateTime end){
        authorizeDoctorOnly();requireOwnDoctor(doctor);range(start,end);
        return rdvs.findAffectedAgendaEntries(doctor,start,end);
    }
    @Override public AgendaEntryDto findAgendaEntry(long id){
        authorize();
        AgendaEntryDto entry=rdvs.findAgendaEntryById(id).orElseThrow(()->new ServiceException("Rendez-vous introuvable."));
        if(!hasRole(ma.dentalsoft.domain.enums.RoleType.SECRETAIRE)&&!entry.medecinId().equals(SessionManager.getSession().id()))
            throw new ServiceException("Accès à cet agenda refusé.");
        return entry;
    }
    @Override public List<DoctorAgendaOptionDto> activeDoctors(){
        authorize();
        List<DoctorAgendaOptionDto> doctors=rdvs.findActiveDoctors();
        if(hasRole(ma.dentalsoft.domain.enums.RoleType.SECRETAIRE))return doctors;
        Long sessionId=SessionManager.getSession().id();
        return doctors.stream().filter(doctor->doctor.id().equals(sessionId)).toList();
    }
    @Override public long activeDossierIdForPatient(long patientId){
        authorize();
        if(patientId<=0)throw new ServiceException("Patient invalide.");
        return rdvs.findActiveDossierIdByPatient(patientId)
                .orElseThrow(()->new ServiceException("Patient introuvable, archivé ou sans dossier médical."));
    }
    @Override public List<AgendaEntryDto> findQueueEntries(LocalDateTime start,LocalDateTime end,Long doctorId){authorize();range(start,end);return rdvs.findQueueEntries(start,end,authorizedDoctorFilter(doctorId));}
    @Override public Rdv findById(long id){authorize();Rdv appointment=rdvs.findById(id).orElseThrow(()->new ServiceException("Rendez-vous introuvable."));if(!hasRole(ma.dentalsoft.domain.enums.RoleType.SECRETAIRE)&&!appointment.medecinId().equals(SessionManager.getSession().id()))throw new ServiceException("Accès à cet agenda refusé.");return appointment;}
    @Override public Rdv create(RdvRequest r){authorize();if(r!=null&&r.medecinId()!=null)requireAppointmentDoctor(r.medecinId());validBooking(r);return tx.execute(()->{rdvs.lockDoctor(r.medecinId());if(rdvs.dossierHasOverlap(r.dossierId(),r.debut(),r.fin(),null))throw new ServiceException("Ce patient a déjà un rendez-vous à cette date et à cet horaire.");if(!rdvs.doctorActive(r.medecinId())||!rdvs.dossierExistsAndPatientActive(r.dossierId()))throw new ServiceException("Le médecin ou le patient n'est plus actif.");if(rdvs.hasOverlap(r.medecinId(),r.debut(),r.fin(),null)||rdvs.overlapsUnavailability(r.medecinId(),r.debut(),r.fin()))throw new ServiceException("Ce créneau est déjà réservé. Veuillez choisir une autre date ou un autre horaire.");return rdvs.save(new Rdv(null,r.dossierId(),r.medecinId(),r.debut(),r.fin(),r.motif(),StatutRdv.PLANIFIE,null));});}
    @Override public Rdv reschedule(long id,RdvRequest r){authorize();if(r!=null&&r.medecinId()!=null)requireAppointmentDoctor(r.medecinId());validBooking(r);return tx.execute(()->{Rdv old=rdvs.findByIdForUpdate(id).orElseThrow(()->new ServiceException("Rendez-vous introuvable."));requireAppointmentDoctor(old.medecinId());if(!reschedulable(old.statut()))throw new ServiceException("Ce rendez-vous ne peut plus être déplacé.");rdvs.lockDoctor(r.medecinId());if(rdvs.dossierHasOverlap(r.dossierId(),r.debut(),r.fin(),id))throw new ServiceException("Ce patient a déjà un rendez-vous à cette date et à cet horaire.");if(!rdvs.doctorActive(r.medecinId())||!rdvs.dossierExistsAndPatientActive(r.dossierId()))throw new ServiceException("Le médecin ou le patient n'est plus actif.");if(rdvs.hasOverlap(r.medecinId(),r.debut(),r.fin(),id)||rdvs.overlapsUnavailability(r.medecinId(),r.debut(),r.fin()))throw new ServiceException("Ce créneau est déjà réservé. Veuillez choisir une autre date ou un autre horaire.");if(!rdvs.update(new Rdv(id,r.dossierId(),r.medecinId(),r.debut(),r.fin(),r.motif(),old.statut(),old.arriveeAt())))throw new ServiceException("Modification impossible.");return rdvs.findById(id).orElseThrow();});}
    private boolean reschedulable(StatutRdv status){return status==StatutRdv.PLANIFIE||status==StatutRdv.CONFIRME;}
    @Override public void transition(long id,StatutRdv next){
        authorize();
        if(!hasRole(ma.dentalsoft.domain.enums.RoleType.SECRETAIRE)&&!hasRole(ma.dentalsoft.domain.enums.RoleType.MEDECIN))
            throw new ServiceException("Accès au changement de statut refusé.");
        if(next==null)throw new ServiceException("Statut obligatoire.");
        tx.execute(()->{
            Rdv appointment=rdvs.findByIdForUpdate(id).orElseThrow(()->new ServiceException("Rendez-vous introuvable."));
            requireAppointmentDoctor(appointment.medecinId());
            if(appointment.statut()==next)return null;
            LocalDateTime now=LocalDateTime.now();
            boolean today=appointment.debut().toLocalDate().equals(now.toLocalDate());
            boolean allowed=switch(appointment.statut()){
                case PLANIFIE->next==StatutRdv.CONFIRME||next==StatutRdv.ANNULE
                        ||next==StatutRdv.ARRIVE&&today
                        ||next==StatutRdv.ABSENT&&!now.isBefore(appointment.fin());
                case CONFIRME->next==StatutRdv.ANNULE
                        ||next==StatutRdv.ABSENT&&!now.isBefore(appointment.fin())
                        ||next==StatutRdv.ARRIVE&&today;
                case ARRIVE->next==StatutRdv.ANNULE||next==StatutRdv.EN_COURS&&today;
                case EN_COURS->next==StatutRdv.TERMINE;
                default->false;
            };
            if(!allowed)throw new ServiceException("Transition de statut non autorisée : "+appointment.statut()+" → "+next+".");
            LocalDateTime arrived=next==StatutRdv.ARRIVE
                    ?(appointment.arriveeAt()==null?now:appointment.arriveeAt()):appointment.arriveeAt();
            if(!rdvs.updateStatus(id,next,arrived))throw new ServiceException("Mise à jour du statut impossible.");
            return null;
        });
    }
    @Override public void startConsultation(long id){
        authorizeDoctorOnly();
        var principal=SessionManager.getSession();
        tx.execute(()->{
            Rdv appointment=rdvs.findByIdForUpdate(id).orElseThrow(()->new ServiceException("Rendez-vous introuvable."));
            if(!Objects.equals(appointment.medecinId(),principal.id()))
                throw new ServiceException("Le rendez-vous n'appartient pas au médecin connecté.");
            if(appointment.statut()!=StatutRdv.ARRIVE)
                throw new ServiceException("Le rendez-vous doit être marqué comme arrivé.");
            if(!appointment.debut().toLocalDate().equals(LocalDate.now()))
                throw new ServiceException("La consultation ne peut démarrer que le jour du rendez-vous.");
            if(!rdvs.updateStatus(id,StatutRdv.EN_COURS,appointment.arriveeAt()))
                throw new ServiceException("Impossible de démarrer la consultation.");
            return null;
        });
    }
    @Override public void markArrived(long id){transition(id,StatutRdv.ARRIVE);}
    @Override public List<Indisponibilite> findUnavailabilities(long doctor,LocalDateTime start,LocalDateTime end){authorizeDoctorOnly();requireOwnDoctor(doctor);range(start,end);return indispos.findByPeriod(doctor,start,end);}
    @Override public List<Indisponibilite> findAllUnavailabilities(long doctor){authorizeDoctorOnly();requireOwnDoctor(doctor);return indispos.findAllByDoctor(doctor);}
    @Override public Indisponibilite findUnavailability(long id,long doctor){authorizeDoctorOnly();requireOwnDoctor(doctor);return indispos.findById(id,doctor).orElseThrow(()->new ServiceException("Indisponibilité introuvable."));}
    private void validateUnavailability(IndisponibiliteRequest request){
        if(request==null||request.medecinId()==null||request.medecinId()<=0)throw new ServiceException("Médecin obligatoire.");
        requireOwnDoctor(request.medecinId());
        range(request.debut(),request.fin());
        if(request.motif()!=null&&request.motif().length()>500)throw new ServiceException("Le motif ne peut pas dépasser 500 caractères.");
        if(!rdvs.doctorActive(request.medecinId()))throw new ServiceException("Médecin inactif ou introuvable.");
    }
    @Override public Indisponibilite createUnavailability(IndisponibiliteRequest request){
        authorizeDoctorOnly();validateUnavailability(request);
        return tx.execute(()->{
            rdvs.lockDoctor(request.medecinId());
            if(indispos.hasOverlap(request.medecinId(),request.debut(),request.fin()))throw new ServiceException("Une indisponibilité chevauche déjà ce créneau.");
            if(rdvs.hasOverlap(request.medecinId(),request.debut(),request.fin(),null))throw new ServiceException("Des rendez-vous actifs occupent ce créneau.");
            return indispos.save(new Indisponibilite(null,request.medecinId(),request.debut(),request.fin(),request.motif(),true));
        });
    }
    @Override public Indisponibilite updateUnavailability(long id,IndisponibiliteRequest request){
        authorizeDoctorOnly();validateUnavailability(request);
        return tx.execute(()->{
            rdvs.lockDoctor(request.medecinId());
            Indisponibilite current=indispos.findById(id,request.medecinId()).orElseThrow(()->new ServiceException("Indisponibilité introuvable ou inactive."));
            if(!current.actif())throw new ServiceException("Une indisponibilité inactive ne peut pas être modifiée.");
            if(indispos.hasOverlap(request.medecinId(),request.debut(),request.fin(),id))throw new ServiceException("Une autre indisponibilité chevauche déjà ce créneau.");
            if(rdvs.hasOverlap(request.medecinId(),request.debut(),request.fin(),null))throw new ServiceException("Des rendez-vous actifs occupent ce créneau.");
            Indisponibilite updated=new Indisponibilite(id,request.medecinId(),request.debut(),request.fin(),request.motif(),true);
            if(!indispos.update(updated))throw new ServiceException("Modification de l'indisponibilité impossible.");
            return updated;
        });
    }
    @Override public void cancelUnavailability(long id,long doctor){
        authorizeDoctorOnly();requireOwnDoctor(doctor);
        tx.execute(()->{
            rdvs.lockDoctor(doctor);
            if(!indispos.deactivate(id,doctor))throw new ServiceException("Indisponibilité introuvable.");
            return null;
        });
    }
}
