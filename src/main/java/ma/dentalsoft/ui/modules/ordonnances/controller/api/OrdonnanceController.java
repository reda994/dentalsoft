package ma.dentalsoft.ui.modules.ordonnances.controller.api;

import ma.dentalsoft.domain.medicaments.Medicament;
import ma.dentalsoft.domain.ordonnances.Ordonnance;
import ma.dentalsoft.domain.ordonnances.Prescription;
import ma.dentalsoft.domain.printing.PrintDocument;
import ma.dentalsoft.dto.clinical.ConsultationDTO;

import java.util.List;

public interface OrdonnanceController {
    List<Ordonnance> findAll();
    List<Medicament> findActiveMedicaments();
    List<ConsultationDTO> findValidatedConsultationsForPatient(Long patientId);
    List<Prescription> findPrescriptions(Long ordonnanceId);
    Ordonnance createDraft(Long consultationId);
    Ordonnance createDraftForPatient(Long patientId, Long consultationId);
    void addPrescription(Long ordonnanceId, Long medicamentId, int quantite, String frequence, int dureeJours);
    void removePrescription(Long ordonnanceId, Long prescriptionId);
    Ordonnance emit(Long ordonnanceId);
    PrintDocument preparePrint(Long ordonnanceId);
}
