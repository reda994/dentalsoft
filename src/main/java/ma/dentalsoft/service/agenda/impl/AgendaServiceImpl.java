package ma.dentalsoft.service.agenda.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.agenda.*;
import ma.dentalsoft.domain.enums.StatutRdv;
import ma.dentalsoft.dto.agenda.request.*;
import ma.dentalsoft.dto.agenda.response.AgendaEntryDto;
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
    @Override public List<AgendaEntryDto> findQueueEntries(LocalDateTime start,LocalDateTime end,Long doctorId){authorize();range(start,end);return rdvs.findQueueEntries(start,end,authorizedDoctorFilter(doctorId));}
    @Override public Rdv findById(long id){authorize();Rdv appointment=rdvs.findById(id).orElseThrow(()->new ServiceException("Rendez-vous introuvable."));if(!hasRole(ma.dentalsoft.domain.enums.RoleType.SECRETAIRE)&&!appointment.medecinId().equals(SessionManager.getSession().id()))throw new ServiceException("Accès à cet agenda refusé.");return appointment;}
    @Override public Rdv create(RdvRequest r){authorize();validBooking(r);return tx.execute(()->{rdvs.lockDoctor(r.medecinId());if(!rdvs.doctorActive(r.medecinId())||!rdvs.dossierExistsAndPatientActive(r.dossierId()))throw new ServiceException("Le médecin ou le patient n'est plus actif.");if(rdvs.hasOverlap(r.medecinId(),r.debut(),r.fin(),null)||rdvs.overlapsUnavailability(r.medecinId(),r.debut(),r.fin()))throw new ServiceException("Ce créneau est déjà réservé. Veuillez choisir une autre date ou un autre horaire.");if(rdvs.dossierHasOverlap(r.dossierId(),r.debut(),r.fin(),null))throw new ServiceException("Ce patient a déjà un rendez-vous à cette date et à cet horaire.");return rdvs.save(new Rdv(null,r.dossierId(),r.medecinId(),r.debut(),r.fin(),r.motif(),StatutRdv.PLANIFIE,null));});}
    @Override public Rdv reschedule(long id,RdvRequest r){authorize();validBooking(r);return tx.execute(()->{Rdv old=rdvs.findByIdForUpdate(id).orElseThrow(()->new ServiceException("Rendez-vous introuvable."));if(!active(old.statut()))throw new ServiceException("Ce rendez-vous ne peut plus être déplacé.");rdvs.lockDoctor(r.medecinId());if(!rdvs.doctorActive(r.medecinId())||!rdvs.dossierExistsAndPatientActive(r.dossierId()))throw new ServiceException("Le médecin ou le patient n'est plus actif.");if(rdvs.hasOverlap(r.medecinId(),r.debut(),r.fin(),id)||rdvs.overlapsUnavailability(r.medecinId(),r.debut(),r.fin()))throw new ServiceException("Ce créneau est déjà réservé. Veuillez choisir une autre date ou un autre horaire.");if(rdvs.dossierHasOverlap(r.dossierId(),r.debut(),r.fin(),id))throw new ServiceException("Ce patient a déjà un rendez-vous à cette date et à cet horaire.");if(!rdvs.update(new Rdv(id,r.dossierId(),r.medecinId(),r.debut(),r.fin(),r.motif(),old.statut(),old.arriveeAt())))throw new ServiceException("Modification impossible.");return rdvs.findById(id).orElseThrow();});}
    private boolean active(StatutRdv s){return s==StatutRdv.PLANIFIE||s==StatutRdv.CONFIRME||s==StatutRdv.ARRIVE||s==StatutRdv.EN_COURS;}
    @Override public void transition(long id,StatutRdv next){
        authorize();
        if(!hasRole(ma.dentalsoft.domain.enums.RoleType.SECRETAIRE))throw new ServiceException("Seule une secrétaire peut modifier le statut d'un rendez-vous.");
        if(next==null)throw new ServiceException("Statut obligatoire.");
        tx.execute(()->{
            Rdv appointment=rdvs.findByIdForUpdate(id).orElseThrow(()->new ServiceException("Rendez-vous introuvable."));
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
    @Override public List<Indisponibilite> findUnavailabilities(long doctor,LocalDateTime start,LocalDateTime end){authorizeDoctorOnly();range(start,end);return indispos.findByPeriod(doctor,start,end);}
    @Override public Indisponibilite createUnavailability(IndisponibiliteRequest r){authorizeDoctorOnly();if(r==null||r.medecinId()==null||r.medecinId()<=0)throw new ServiceException("Médecin obligatoire.");range(r.debut(),r.fin());if(r.motif()!=null&&r.motif().length()>500)throw new ServiceException("Le motif ne peut pas dépasser 500 caractères.");if(!rdvs.doctorActive(r.medecinId()))throw new ServiceException("Médecin inactif ou introuvable.");return tx.execute(()->{rdvs.lockDoctor(r.medecinId());if(indispos.hasOverlap(r.medecinId(),r.debut(),r.fin()))throw new ServiceException("Une indisponibilité chevauche déjà ce créneau.");if(rdvs.hasOverlap(r.medecinId(),r.debut(),r.fin(),null))throw new ServiceException("Des rendez-vous actifs occupent ce créneau.");return indispos.save(new Indisponibilite(null,r.medecinId(),r.debut(),r.fin(),r.motif(),true));});}
    @Override public void cancelUnavailability(long id,long doctor){authorizeDoctorOnly();if(!indispos.deactivate(id,doctor))throw new ServiceException("Indisponibilité introuvable.");}
}
