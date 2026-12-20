package ma.dentalsoft.ui.modules.ordonnances.controller.impl;

import ma.dentalsoft.domain.medicaments.Medicament;
import ma.dentalsoft.domain.ordonnances.Ordonnance;
import ma.dentalsoft.domain.ordonnances.Prescription;
import ma.dentalsoft.domain.printing.PrintDocument;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.service.ordonnances.api.OrdonnanceService;
import ma.dentalsoft.ui.modules.ordonnances.controller.api.OrdonnanceController;

import java.util.List;

public class OrdonnanceControllerImpl implements OrdonnanceController {
    private final OrdonnanceService ordonnanceService;

    public OrdonnanceControllerImpl(OrdonnanceService ordonnanceService) {
        this.ordonnanceService = ordonnanceService;
    }

    @Override public List<Ordonnance> findAll() { return ordonnanceService.findAll(); }
    @Override public List<Medicament> findActiveMedicaments() { return ordonnanceService.findActiveMedicaments(); }
    @Override public List<ConsultationDTO> findValidatedConsultationsForPatient(Long patientId) { return ordonnanceService.findValidatedConsultationsForPatient(patientId); }
    @Override public List<Prescription> findPrescriptions(Long ordonnanceId) {
        return ordonnanceService.findPrescriptions(ordonnanceId);
    }
    @Override public Ordonnance createDraft(Long consultationId) { return ordonnanceService.createDraft(consultationId); }
    @Override public Ordonnance createDraftForPatient(Long patientId, Long consultationId) { return ordonnanceService.createDraftForPatient(patientId, consultationId); }
    @Override public void addPrescription(Long ordonnanceId, Long medicamentId, int quantite,
                                          String frequence, int dureeJours) {
        ordonnanceService.addPrescription(ordonnanceId, medicamentId, quantite, frequence, dureeJours);
    }
    @Override public void removePrescription(Long ordonnanceId, Long prescriptionId) {
        ordonnanceService.removePrescription(ordonnanceId, prescriptionId);
    }
    @Override public Ordonnance emit(Long ordonnanceId) { return ordonnanceService.emit(ordonnanceId); }
    @Override public PrintDocument preparePrint(Long ordonnanceId) { return ordonnanceService.preparePrint(ordonnanceId); }
}
