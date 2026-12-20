package ma.dentalsoft.service.clinical.impl;

import ma.dentalsoft.domain.clinical.Acte;
import ma.dentalsoft.domain.clinical.Intervention;
import ma.dentalsoft.dto.clinical.InterventionDTO;
import ma.dentalsoft.dto.clinical.ActeCategoryStatisticDTO;
import ma.dentalsoft.repository.api.clinical.ActeRepo;
import ma.dentalsoft.repository.api.clinical.ConsultationRepo;
import ma.dentalsoft.repository.api.clinical.InterventionRepo;
import ma.dentalsoft.service.clinical.ClinicalAccess;
import ma.dentalsoft.service.clinical.api.InterventionService;
import ma.dentalsoft.service.shared.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class InterventionServiceImpl implements InterventionService {
    private final InterventionRepo interventionRepo;
    private final ConsultationRepo consultationRepo;
    private final ActeRepo acteRepo;
    private final JdbcTransactionManager transactionManager;

    public InterventionServiceImpl(InterventionRepo interventionRepo, ConsultationRepo consultationRepo,
                                   ActeRepo acteRepo, JdbcTransactionManager transactionManager) {
        if (interventionRepo == null || consultationRepo == null || acteRepo == null || transactionManager == null)
            throw new IllegalArgumentException("Les repositories et le gestionnaire de transaction sont obligatoires");
        this.interventionRepo = interventionRepo;
        this.consultationRepo = consultationRepo;
        this.acteRepo = acteRepo;
        this.transactionManager = transactionManager;
    }

    @Override
    public InterventionDTO add(InterventionDTO dto) {
        ClinicalAccess.require("CLINICAL_WRITE");
        validateDto(dto);
        return transactionManager.execute(() -> {
            requireDraft(dto.idConsultation());
            var acte = acteRepo.findById(dto.idActe())
                    .filter(Acte::isActif)
                    .orElseThrow(() -> new ServiceException("Acte absent ou désactivé"));
            Intervention intervention = new Intervention(null, dto.idConsultation(), acte.getIdActe(),
                    acte.getLibelle(), dto.dent(), dto.quantite(), acte.getPrixBase());
            return toDto(interventionRepo.save(intervention));
        });
    }

    @Override
    public boolean update(InterventionDTO dto) {
        ClinicalAccess.require("CLINICAL_WRITE");
        validateDto(dto);
        if (dto.idIntervention() == null) throw new IllegalArgumentException("L'identifiant de l'intervention est obligatoire");
        return transactionManager.execute(() -> {
            Intervention existing = interventionRepo.findById(dto.idIntervention())
                    .orElseThrow(() -> new ServiceException("Intervention introuvable"));
            if (!existing.getIdConsultation().equals(dto.idConsultation()))
                throw new ServiceException("Une intervention ne peut pas être déplacée vers une autre consultation");
            requireDraft(existing.getIdConsultation());
            var acte = acteRepo.findById(dto.idActe())
                    .filter(Acte::isActif)
                    .orElseThrow(() -> new ServiceException("Acte absent ou désactivé"));
            existing.setIdActe(acte.getIdActe());
            existing.setLibelleActeSnapshot(acte.getLibelle());
            existing.setDent(dto.dent());
            existing.setQuantite(dto.quantite());
            existing.setPrixUnitaire(acte.getPrixBase());
            return interventionRepo.update(existing);
        });
    }

    @Override
    public boolean delete(Long id) {
        ClinicalAccess.require("CLINICAL_WRITE");
        return transactionManager.execute(() -> {
            Intervention intervention = interventionRepo.findById(id)
                    .orElseThrow(() -> new ServiceException("Intervention introuvable"));
            requireDraft(intervention.getIdConsultation());
            if (!interventionRepo.deleteById(id))
                throw new ServiceException("Une intervention liée à une facture ne peut plus être modifiée");
            return true;
        });
    }

    @Override
    public List<InterventionDTO> findByConsultationId(Long idConsultation) {
        ClinicalAccess.require("CLINICAL_READ");
        return interventionRepo.findByConsultationId(idConsultation).stream()
                .map(InterventionServiceImpl::toDto).toList();
    }

    @Override
    public BigDecimal calculateSubtotal(Long idIntervention) {
        ClinicalAccess.require("CLINICAL_READ");
        return interventionRepo.findById(idIntervention)
                .orElseThrow(() -> new ServiceException("Intervention introuvable"))
                .getSousTotal();
    }

    @Override
    public BigDecimal calculateConsultationTotal(Long idConsultation) {
        ClinicalAccess.require("CLINICAL_READ");
        return interventionRepo.findByConsultationId(idConsultation).stream()
                .map(Intervention::getSousTotal)
                .reduce(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public List<ActeCategoryStatisticDTO> statisticsByActCategory() {
        ClinicalAccess.require("CLINICAL_READ");
        return interventionRepo.statisticsByActCategory();
    }

    @Override
    public List<ActeCategoryStatisticDTO> statisticsByActCategoryForDossier(Long idDossier) {
        ClinicalAccess.require("CLINICAL_READ");
        if (idDossier == null || idDossier <= 0)
            throw new IllegalArgumentException("Un identifiant de dossier valide est obligatoire");
        return interventionRepo.statisticsByActCategoryForDossier(idDossier);
    }

    private void requireDraft(Long idConsultation) {
        var consultation = consultationRepo.findById(idConsultation)
                .orElseThrow(() -> new ServiceException("Consultation introuvable"));
        if (!"BROUILLON".equals(consultation.getStatut()))
            throw new ServiceException("Seules les consultations brouillon peuvent recevoir des interventions");
        var principal = ClinicalAccess.require("CLINICAL_WRITE");
        if (!principal.id().equals(consultation.getIdMedecin()))
            throw new ServiceException("Seul le médecin responsable peut gérer les interventions");
    }

    private static void validateDto(InterventionDTO dto) {
        if (dto == null) throw new IllegalArgumentException("InterventionDTO est obligatoire");
        if (dto.idConsultation() == null || dto.idActe() == null)
            throw new IllegalArgumentException("La consultation et l'acte sont obligatoires");
        if (dto.quantite() <= 0) throw new IllegalArgumentException("La quantité doit être positive");
    }

    private static InterventionDTO toDto(Intervention intervention) {
        return new InterventionDTO(intervention.getIdIntervention(), intervention.getIdConsultation(),
                intervention.getIdActe(), intervention.getLibelleActeSnapshot(), intervention.getDent(),
                intervention.getQuantite(), intervention.getPrixUnitaire());
    }
}
