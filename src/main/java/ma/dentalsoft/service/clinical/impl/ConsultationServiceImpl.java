package ma.dentalsoft.service.clinical.impl;

import ma.dentalsoft.domain.clinical.Consultation;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.repository.api.clinical.ConsultationRepo;
import ma.dentalsoft.service.clinical.ClinicalAccess;
import ma.dentalsoft.service.clinical.api.ConsultationService;
import ma.dentalsoft.service.shared.ServiceException;

import java.util.List;
import java.util.Optional;

public class ConsultationServiceImpl implements ConsultationService {
    private final ConsultationRepo consultationRepo;

    public ConsultationServiceImpl(ConsultationRepo consultationRepo) {
        if (consultationRepo == null) throw new IllegalArgumentException("ConsultationRepo est obligatoire");
        this.consultationRepo = consultationRepo;
    }

    @Override
    public ConsultationDTO create(ConsultationDTO dto) {
        var doctor = ClinicalAccess.require("CLINICAL_WRITE");
        if (dto == null) throw new IllegalArgumentException("ConsultationDTO est obligatoire");
        Consultation consultation = new Consultation(null, dto.idDossier(), doctor.id(), dto.idRdv(),
                dto.dateConsultation(), dto.observation(), "BROUILLON");
        return toDto(consultationRepo.save(consultation));
    }

    @Override
    public boolean update(ConsultationDTO dto) {
        var doctor = ClinicalAccess.require("CLINICAL_WRITE");
        if (dto == null || dto.idConsultation() == null) throw new IllegalArgumentException("La consultation est obligatoire");
        Consultation existing = consultationRepo.findById(dto.idConsultation())
                .orElseThrow(() -> new ServiceException("Consultation introuvable"));
        requireEditableBy(existing, doctor.id());
        Consultation changes = new Consultation(dto.idConsultation(), dto.idDossier(), doctor.id(), dto.idRdv(),
                dto.dateConsultation(), dto.observation(), existing.getStatut());
        return consultationRepo.update(changes);
    }

    @Override
    public boolean validate(Long id) {
        var doctor = ClinicalAccess.require("CLINICAL_WRITE");
        Consultation consultation = consultationRepo.findById(id)
                .orElseThrow(() -> new ServiceException("Consultation introuvable"));
        requireEditableBy(consultation, doctor.id());
        return consultationRepo.validateById(id);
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

    private static void requireEditableBy(Consultation consultation, Long doctorId) {
        if (!"BROUILLON".equals(consultation.getStatut()))
            throw new ServiceException("Une consultation validée ne peut plus être modifiée");
        if (!doctorId.equals(consultation.getIdMedecin()))
            throw new ServiceException("Seul le médecin responsable peut modifier cette consultation");
    }

    private static ConsultationDTO toDto(Consultation consultation) {
        return new ConsultationDTO(consultation.getIdConsultation(), consultation.getIdDossier(),
                consultation.getIdMedecin(), consultation.getIdRdv(), consultation.getDateConsultation(),
                consultation.getObservation(), consultation.getStatut());
    }
}
