package ma.dentalsoft.service.clinical.impl;

import ma.dentalsoft.domain.clinical.Consultation;
import ma.dentalsoft.domain.enums.StatutRdv;
import ma.dentalsoft.service.agenda.api.AgendaService;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.repository.api.clinical.ConsultationRepo;
import ma.dentalsoft.service.patient.api.PatientService;
import ma.dentalsoft.service.clinical.ClinicalAccess;
import ma.dentalsoft.service.clinical.api.ConsultationService;
import ma.dentalsoft.service.shared.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;

import java.util.List;
import java.util.Optional;

public class ConsultationServiceImpl implements ConsultationService {
    private final ConsultationRepo consultationRepo;
    private final PatientService patientService;
    private final JdbcTransactionManager transactionManager;
    private final AgendaService agendaService;

    public ConsultationServiceImpl(ConsultationRepo consultationRepo, PatientService patientService,
                                   JdbcTransactionManager transactionManager) {
        this(consultationRepo, patientService, transactionManager, null);
    }

    public ConsultationServiceImpl(ConsultationRepo consultationRepo, PatientService patientService,
                                   JdbcTransactionManager transactionManager, AgendaService agendaService) {
        if (consultationRepo == null || patientService == null || transactionManager == null)
            throw new IllegalArgumentException("Le repository, PatientService et le gestionnaire de transaction sont obligatoires");
        this.consultationRepo = consultationRepo;
        this.patientService = patientService;
        this.transactionManager = transactionManager;
        this.agendaService = agendaService;
    }

    @Override
    public ConsultationDTO create(ConsultationDTO dto) {
        var doctor = ClinicalAccess.require("CLINICAL_WRITE");
        if (dto == null) throw new IllegalArgumentException("ConsultationDTO est obligatoire");
        Consultation consultation = new Consultation(null, dto.idDossier(), doctor.id(), dto.idRdv(),
                dto.dateConsultation(), dto.observation(), "BROUILLON");
        return transactionManager.execute(() -> {
            requirePatientNotArchived(dto.idDossier());
            if (dto.idRdv() != null) {
                if (agendaService == null) throw new ServiceException("Le service des rendez-vous n'est pas disponible");
                var rdv = agendaService.findById(dto.idRdv());
                if (!dto.idDossier().equals(rdv.dossierId()) || !doctor.id().equals(rdv.medecinId()))
                    throw new ServiceException("Le rendez-vous doit appartenir au dossier et au médecin connectés");
                if (rdv.statut() == StatutRdv.ARRIVE) {
                    agendaService.startConsultation(dto.idRdv());
                } else if (rdv.statut() != StatutRdv.EN_COURS) {
                    throw new ServiceException("Le rendez-vous doit d’abord être démarré dans l’agenda avant la consultation");
                }
            }
            return toDto(consultationRepo.save(consultation));
        });
    }

    @Override
    public boolean update(ConsultationDTO dto) {
        var doctor = ClinicalAccess.require("CLINICAL_WRITE");
        if (dto == null || dto.idConsultation() == null) throw new IllegalArgumentException("La consultation est obligatoire");
        return transactionManager.execute(() -> {
            Consultation existing = consultationRepo.findById(dto.idConsultation())
                    .orElseThrow(() -> new ServiceException("Consultation introuvable"));
            requireEditableBy(existing, doctor.id());
            requirePatientNotArchived(dto.idDossier());
            Consultation changes = new Consultation(dto.idConsultation(), dto.idDossier(), doctor.id(), dto.idRdv(),
                    dto.dateConsultation(), dto.observation(), existing.getStatut());
            return consultationRepo.update(changes);
        });
    }

    @Override
    public boolean validate(Long id) {
        var doctor = ClinicalAccess.require("CLINICAL_WRITE");
        return transactionManager.execute(() -> {
            Consultation consultation = consultationRepo.findById(id)
                    .orElseThrow(() -> new ServiceException("Consultation introuvable"));
            requireEditableBy(consultation, doctor.id());
            requirePatientNotArchived(consultation.getIdDossier());
            return consultationRepo.validateById(id);
        });
    }

    @Override
    public Optional<ConsultationDTO> findById(Long id) {
        ClinicalAccess.require("CLINICAL_READ");
        return consultationRepo.findById(id).map(ConsultationServiceImpl::toDto);
    }

    @Override
    public List<ConsultationDTO> findAll() {
        ClinicalAccess.require("CLINICAL_READ");
        return consultationRepo.findAll().stream().map(ConsultationServiceImpl::toDto).toList();
    }

    @Override
    public List<ConsultationDTO> findValidated() {
        ClinicalAccess.require("CLINICAL_READ");
        return consultationRepo.findValidated().stream().map(ConsultationServiceImpl::toDto).toList();
    }

    @Override
    public List<ConsultationDTO> findValidatedByPatientId(Long patientId) {
        ClinicalAccess.require("CLINICAL_READ");
        if (patientId == null || patientId <= 0) throw new ServiceException("Patient invalide");
        patientService.findNonArchivedById(patientId);
        return consultationRepo.findValidatedByPatientId(patientId).stream()
                .map(ConsultationServiceImpl::toDto).toList();
    }

    private static void requireEditableBy(Consultation consultation, Long doctorId) {
        if (!"BROUILLON".equals(consultation.getStatut()))
            throw new ServiceException("Une consultation validée ne peut plus être modifiée");
        if (!doctorId.equals(consultation.getIdMedecin()))
            throw new ServiceException("Seul le médecin responsable peut modifier cette consultation");
    }

    private void requirePatientNotArchived(Long idDossier) {
        Long patientId = consultationRepo.findPatientIdByDossierId(idDossier)
                .orElseThrow(() -> new ServiceException("Dossier médical introuvable"));
        patientService.findNonArchivedById(patientId);
    }

    private static ConsultationDTO toDto(Consultation consultation) {
        return new ConsultationDTO(consultation.getIdConsultation(), consultation.getIdDossier(),
                consultation.getIdMedecin(), consultation.getIdRdv(), consultation.getDateConsultation(),
                consultation.getObservation(), consultation.getStatut());
    }
}
