package ma.dentalsoft.ui.modules.certificats.controller.impl;

import ma.dentalsoft.domain.certificats.Certificat;
import ma.dentalsoft.domain.printing.PrintDocument;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.service.certificats.api.CertificatService;
import ma.dentalsoft.ui.modules.certificats.controller.api.CertificatController;

import java.time.LocalDate;
import java.util.List;

public class CertificatControllerImpl implements CertificatController {
    private final CertificatService certificatService;

    public CertificatControllerImpl(CertificatService certificatService) {
        this.certificatService = certificatService;
    }

    @Override public List<Certificat> findAll() { return certificatService.findAll(); }
    @Override public List<ConsultationDTO> findValidatedConsultationsForPatient(Long patientId) { return certificatService.findValidatedConsultationsForPatient(patientId); }
    @Override public Certificat createDraft(Long consultationId, LocalDate dateDebut, LocalDate dateFin, String motif) {
        return certificatService.createDraft(consultationId, dateDebut, dateFin, motif);
    }
    @Override public Certificat createDraftForPatient(Long patientId, Long consultationId, LocalDate dateDebut,
                                                      LocalDate dateFin, String motif) {
        return certificatService.createDraftForPatient(patientId, consultationId, dateDebut, dateFin, motif);
    }
    @Override public void updateDraft(Long id, LocalDate dateDebut, LocalDate dateFin, String motif) {
        certificatService.updateDraft(id, dateDebut, dateFin, motif);
    }
    @Override public Certificat emit(Long id) { return certificatService.emit(id); }
    @Override public PrintDocument preparePrint(Long id) { return certificatService.preparePrint(id); }
}
