package ma.dentalsoft.service.patient.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.patient.Patient;
import ma.dentalsoft.dto.patient.request.*;
import ma.dentalsoft.dto.patient.response.*;
import ma.dentalsoft.repository.api.patient.*;
import ma.dentalsoft.service.patient.api.*;
import ma.dentalsoft.service.shared.exception.ServiceException;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

public final class PatientServiceImpl implements PatientService, PatientRegistrationService {
    private final PatientRepo patients;
    private final DossierMedicalRepo dossiers;
    private final ma.dentalsoft.service.shared.transaction.JdbcTransactionManager transactions;
    public PatientServiceImpl(PatientRepo patients, DossierMedicalRepo dossiers, ma.dentalsoft.service.shared.transaction.JdbcTransactionManager transactions) { this.patients=patients; this.dossiers=dossiers; this.transactions=transactions; }

    @Override public PatientDetailsDto register(PatientCreateRequest r) {
        require("PATIENT_CREATE");
        if(r==null)throw new ServiceException("Les informations du patient sont obligatoires");
        validate(r.nom(),r.prenom(),r.dateNaissance());
        validateOptional(r.cin(),30,"CIN");validateOptional(r.passeport(),50,"Passeport");validateOptional(r.telephone(),30,"Téléphone");validateEmail(r.email());validateOptional(r.adresse(),255,"Adresse");validateOptional(r.profession(),120,"Profession");validateOptional(r.mutuelle(),150,"Mutuelle");validateOptional(r.numeroAssurance(),100,"Numéro d'assurance");validateOptional(r.contactUrgenceNom(),200,"Nom du contact d'urgence");validateOptional(r.contactUrgenceTelephone(),30,"Téléphone du contact d'urgence");
        return transactions.execute(() -> {
            Patient created=patients.insert(new Patient(null,clean(r.nom()),clean(r.prenom()),r.dateNaissance(),r.sexe(),clean(r.cin()),clean(r.passeport()),clean(r.telephone()),clean(r.email()),clean(r.adresse()),clean(r.profession()),"INCONNU",clean(r.mutuelle()),clean(r.numeroAssurance()),clean(r.contactUrgenceNom()),clean(r.contactUrgenceTelephone()),false,null));
            var principal=SessionManager.getSession();
            boolean isDoctor = principal != null && (principal.role() == RoleType.MEDECIN ||
                    principal.roles() != null && principal.roles().contains(RoleType.MEDECIN));
            Long doctorId=isDoctor ? principal.id() : null;
            dossiers.insert(created.id(),doctorId);
            return details(created);
        });
    }
    @Override public PatientDetailsDto findById(long id) { require("PATIENT_READ"); Patient p=patients.findById(id); if(p==null) throw new ServiceException("Patient introuvable"); return details(p); }
    @Override public Patient findNonArchivedById(long id) { require("PATIENT_READ"); Patient p=patients.findByIdAndNotArchived(id); if(p==null) throw new ServiceException("Patient introuvable ou archivé"); return p; }
    @Override public long dossierIdForPatient(long id) { require("PATIENT_READ"); if(patients.findByIdAndNotArchived(id)==null) throw new ServiceException("Patient introuvable ou archivé"); var dossier=dossiers.findByPatientId(id); if(dossier==null) throw new ServiceException("Dossier médical introuvable"); return dossier.id(); }
    @Override public PatientPageDto search(String query,boolean includeArchived,int page,int pageSize,PatientSortField sort,SortDirection direction) {
        require("PATIENT_READ"); if(page<0) throw new ServiceException("Le numéro de page doit être positif ou nul"); if(pageSize<1||pageSize>200) throw new ServiceException("La taille de page doit être comprise entre 1 et 200");
        long total=patients.count(query,includeArchived); long offset=Math.multiplyExact((long)page,pageSize); if(offset>Integer.MAX_VALUE) throw new ServiceException("Page demandée trop grande");
        List<PatientSummaryDto> items=patients.search(query,includeArchived,sort,direction,(int)offset,pageSize).stream().map(p->new PatientSummaryDto(p.id(),p.nom(),p.prenom(),p.dateNaissance(),age(p.dateNaissance()),p.telephone(),p.email(),p.archive())).toList();
        return new PatientPageDto(items,page,pageSize,total,(total+pageSize-1)/pageSize);
    }
    @Override public PatientStatisticsDto statistics() {
        require("PATIENT_READ");
        var stats = patients.statistics(LocalDate.now());
        return new PatientStatisticsDto(stats.men(), stats.women(), stats.children(), stats.total(), stats.addedToday());
    }
    @Override public PatientDetailsDto update(long id,PatientUpdateRequest r) {
        require("PATIENT_UPDATE");
        if(r==null)throw new ServiceException("Les informations du patient sont obligatoires");
        validate(r.nom(),r.prenom(),r.dateNaissance());
        validateOptional(r.cin(),30,"CIN");validateOptional(r.passeport(),50,"Passeport");validateOptional(r.telephone(),30,"Téléphone");validateEmail(r.email());validateOptional(r.adresse(),255,"Adresse");validateOptional(r.profession(),120,"Profession");validateOptional(r.mutuelle(),150,"Mutuelle");validateOptional(r.numeroAssurance(),100,"Numéro d'assurance");validateOptional(r.contactUrgenceNom(),200,"Nom du contact d'urgence");validateOptional(r.contactUrgenceTelephone(),30,"Téléphone du contact d'urgence");
        Patient old=findUnarchived(id);
        Patient updated=new Patient(id,clean(r.nom()),clean(r.prenom()),r.dateNaissance(),r.sexe(),clean(r.cin()),clean(r.passeport()),clean(r.telephone()),clean(r.email()),clean(r.adresse()),clean(r.profession()),old.groupeSanguin(),clean(r.mutuelle()),clean(r.numeroAssurance()),clean(r.contactUrgenceNom()),clean(r.contactUrgenceTelephone()),old.archive(),old.createdAt());
        if(!patients.update(updated)) throw new ServiceException("Patient introuvable ou archivé"); return details(updated);
    }
    @Override public void archive(long id) { require("PATIENT_ARCHIVE"); if(patients.findById(id)==null) throw new ServiceException("Patient introuvable"); if(!patients.setArchived(id,true)) throw new ServiceException("Le patient est déjà archivé"); }
    @Override public void unarchive(long id) { require("PATIENT_ARCHIVE"); if(patients.findById(id)==null) throw new ServiceException("Patient introuvable"); if(!patients.setArchived(id,false)) throw new ServiceException("Le patient n'est pas archivé"); }
    @Override public DossierMedicalDto getDossier(long patientId) { require("PATIENT_READ"); Patient p=patients.findById(patientId); if(p==null) throw new ServiceException("Patient introuvable"); var d=dossiers.findByPatientId(patientId); if(d==null) throw new ServiceException("Dossier médical introuvable"); return new DossierMedicalDto(d.id(),d.numero(),d.patientId(),d.dateCreation(),d.dateDerniereMiseAJour()); }
    private Patient findUnarchived(long id){Patient p=patients.findByIdAndNotArchived(id);if(p==null)throw new ServiceException("Patient introuvable ou archivé");return p;}
    private static void validate(String nom,String prenom,LocalDate dob){if(nom==null||nom.isBlank())throw new ServiceException("Le nom est obligatoire");if(prenom==null||prenom.isBlank())throw new ServiceException("Le prénom est obligatoire");validateOptional(nom,100,"Nom");validateOptional(prenom,100,"Prénom");if(dob==null)throw new ServiceException("La date de naissance est obligatoire");if(dob.isAfter(LocalDate.now()))throw new ServiceException("La date de naissance ne peut pas être dans le futur");}
    private static void validateOptional(String value,int max,String label){if(value!=null&&value.trim().length()>max)throw new ServiceException(label+" ne peut pas dépasser "+max+" caractères");}
    private static void validateEmail(String email){if(email!=null&&!email.isBlank()&&!email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))throw new ServiceException("Adresse email invalide");validateOptional(email,190,"Email");}
    private static String clean(String value){return value==null||value.isBlank()?null:value.trim();}
    private static int age(LocalDate dob){return Period.between(dob,LocalDate.now()).getYears();}
    private static PatientDetailsDto details(Patient p){return new PatientDetailsDto(p.id(),p.nom(),p.prenom(),p.dateNaissance(),age(p.dateNaissance()),p.sexe(),p.cin(),p.passeport(),p.telephone(),p.email(),p.adresse(),p.profession(),p.mutuelle(),p.numeroAssurance(),p.contactUrgenceNom(),p.contactUrgenceTelephone(),p.archive(),p.createdAt());}
    private static void require(String privilege){if(!SessionManager.hasPrivilege(privilege))throw new ServiceException("Accès refusé : privilège " + privilege + " requis");}
}
