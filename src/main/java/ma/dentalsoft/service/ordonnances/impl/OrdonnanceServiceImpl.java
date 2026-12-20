package ma.dentalsoft.service.ordonnances.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.medicaments.Medicament;
import ma.dentalsoft.domain.ordonnances.Ordonnance;
import ma.dentalsoft.domain.ordonnances.OrdonnanceStatut;
import ma.dentalsoft.domain.ordonnances.Prescription;
import ma.dentalsoft.domain.printing.PrintDocument;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.repository.api.medicaments.MedicamentRepo;
import ma.dentalsoft.repository.api.ordonnances.OrdonnanceRepo;
import ma.dentalsoft.service.ordonnances.api.ConsultationLookup;
import ma.dentalsoft.service.ordonnances.api.OrdonnanceService;
import ma.dentalsoft.service.printing.HtmlEscaper;
import ma.dentalsoft.service.shared.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class OrdonnanceServiceImpl implements OrdonnanceService {
    private final OrdonnanceRepo ordonnanceRepo;
    private final MedicamentRepo medicamentRepo;
    private final ConsultationLookup consultationLookup;
    private final JdbcTransactionManager transactionManager;

    public OrdonnanceServiceImpl(OrdonnanceRepo ordonnanceRepo, MedicamentRepo medicamentRepo,
                                 ConsultationLookup consultationLookup,
                                 JdbcTransactionManager transactionManager) {
        this.ordonnanceRepo = ordonnanceRepo;
        this.medicamentRepo = medicamentRepo;
        this.consultationLookup = consultationLookup;
        this.transactionManager = transactionManager;
    }

    @Override
    public List<Ordonnance> findAll() {
        requireDoctor();
        return ordonnanceRepo.findAll();
    }

    @Override
    public List<Medicament> findActiveMedicaments() {
        requireDoctor();
        return medicamentRepo.findAll().stream().filter(Medicament::actif).toList();
    }

    @Override
    public List<ConsultationDTO> findValidatedConsultationsForPatient(Long patientId) {
        requireDoctor();
        return consultationLookup.findValidatedForPatient(patientId);
    }

    @Override
    public List<Prescription> findPrescriptions(Long ordonnanceId) {
        requireDoctor();
        requireOrdonnance(ordonnanceId);
        return ordonnanceRepo.findPrescriptions(ordonnanceId);
    }

    @Override
    public Ordonnance createDraft(Long consultationId) {
        requireDoctor();
        if (!consultationLookup.exists(consultationId)) {
            throw new ServiceException("La consultation indiquée est introuvable");
        }
        return ordonnanceRepo.createDraft(consultationId);
    }

    @Override
    public Ordonnance createDraftForPatient(Long patientId, Long consultationId) {
        requireDoctor();
        if (!consultationLookup.belongsToPatientAndIsValidated(consultationId, patientId))
            throw new ServiceException("La consultation sélectionnée n'appartient pas au patient ou n'est pas validée");
        return ordonnanceRepo.createDraft(consultationId);
    }

    @Override
    public void addPrescription(Long ordonnanceId, Long medicamentId, int quantite,
                                String frequence, int dureeJours) {
        requireDoctor();
        requireDraft(ordonnanceId);
        if (medicamentId == null || findActiveMedicaments().stream()
                .noneMatch(medicament -> medicament.id().equals(medicamentId))) {
            throw new ServiceException("Sélectionnez un médicament actif");
        }
        if (quantite <= 0) throw new ServiceException("La quantité doit être supérieure à zéro");
        if (dureeJours <= 0) throw new ServiceException("La durée doit être supérieure à zéro");
        if (frequence == null || frequence.isBlank()) throw new ServiceException("La fréquence est obligatoire");
        var prescription = new Prescription(null, ordonnanceId, medicamentId, null,
                quantite, frequence.trim(), dureeJours);
        if (!ordonnanceRepo.addPrescription(ordonnanceId, prescription)) {
            throw new ServiceException("Impossible d'ajouter la prescription : vérifiez le brouillon et le médicament actif");
        }
    }

    @Override
    public void removePrescription(Long ordonnanceId, Long prescriptionId) {
        requireDoctor();
        requireDraft(ordonnanceId);
        if (prescriptionId == null || !ordonnanceRepo.removePrescription(ordonnanceId, prescriptionId)) {
            throw new ServiceException("La prescription est introuvable ou l'ordonnance n'est plus modifiable");
        }
    }

    @Override
    public Ordonnance emit(Long ordonnanceId) {
        requireDoctor();
        if (ordonnanceId == null) throw new ServiceException("L'ordonnance est obligatoire");
        return transactionManager.execute(() -> {
            Ordonnance ordonnance = ordonnanceRepo.findByIdForUpdate(ordonnanceId);
            if (ordonnance == null) throw new ServiceException("L'ordonnance est introuvable");
            if (ordonnance.statut() != OrdonnanceStatut.BROUILLON) {
                throw new ServiceException("Une ordonnance émise ne peut plus être modifiée");
            }

            List<Prescription> prescriptions = ordonnanceRepo.findPrescriptions(ordonnanceId);
            if (prescriptions.isEmpty()) {
                throw new ServiceException("Ajoutez au moins une prescription avant l'émission");
            }
            for (Prescription prescription : prescriptions) {
                if (prescription.quantite() <= 0) throw new ServiceException("La quantité doit être supérieure à zéro");
                if (prescription.dureeJours() <= 0) throw new ServiceException("La durée doit être supérieure à zéro");
                if (prescription.frequence() == null || prescription.frequence().isBlank()) {
                    throw new ServiceException("La fréquence est obligatoire");
                }
            }

            Map<Long, Medicament> medicamentsActifs = medicamentRepo.findAll().stream()
                    .filter(Medicament::actif)
                    .collect(Collectors.toMap(Medicament::id, Function.identity()));
            if (prescriptions.stream().anyMatch(p -> !medicamentsActifs.containsKey(p.medicamentId()))) {
                throw new ServiceException("Un médicament de l'ordonnance a été désactivé");
            }
            if (ordonnanceRepo.freezePrescriptionNames(ordonnanceId) != prescriptions.size()) {
                throw new ServiceException("Les noms des médicaments n'ont pas été figés");
            }
            if (!ordonnanceRepo.markIssued(ordonnanceId, LocalDateTime.now())) {
                throw new ServiceException("L'ordonnance n'a pas pu être émise");
            }
            return ordonnanceRepo.findById(ordonnanceId);
        });
    }

    @Override
    public PrintDocument preparePrint(Long ordonnanceId) {
        requireDoctor();
        Ordonnance ordonnance = requireOrdonnance(ordonnanceId);
        if (ordonnance.statut() != OrdonnanceStatut.EMIS) {
            throw new ServiceException("Seule une ordonnance émise peut être imprimée");
        }
        List<Prescription> prescriptions = ordonnanceRepo.findPrescriptions(ordonnanceId);
        if (prescriptions.isEmpty()) {
            throw new ServiceException("Cette ordonnance ne contient aucune prescription");
        }

        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        StringBuilder html = new StringBuilder("""
                <!DOCTYPE html>
                <html lang="fr"><head><meta charset="UTF-8">
                <style>
                  body { font-family: Arial, sans-serif; color: #182c3e; margin: 28px; }
                  h1 { color: #0b2f59; text-align: center; margin-bottom: 28px; }
                  .meta { margin: 8px 0; }
                  table { width: 100%; border-collapse: collapse; margin-top: 22px; }
                  th, td { border: 1px solid #9aaeba; padding: 10px; text-align: left; }
                  th { background: #eaf2f6; color: #0b2f59; }
                  .signature { margin-top: 60px; text-align: right; }
                </style></head><body>
                <h1>Ordonnance médicale</h1>
                """);
        html.append("<p class=\"meta\"><strong>Numéro :</strong> ")
                .append(HtmlEscaper.escapeText(String.valueOf(ordonnance.id()))).append("</p>")
                .append("<p class=\"meta\"><strong>Consultation :</strong> ")
                .append(HtmlEscaper.escapeText(String.valueOf(ordonnance.consultationId()))).append("</p>")
                .append("<p class=\"meta\"><strong>Date de création :</strong> ")
                .append(HtmlEscaper.escapeText(formatDate(ordonnance.dateCreation(), dateFormat))).append("</p>")
                .append("<p class=\"meta\"><strong>Date d'émission :</strong> ")
                .append(HtmlEscaper.escapeText(formatDate(ordonnance.dateEmission(), dateFormat))).append("</p>")
                .append("<table><thead><tr><th>Médicament</th><th>Quantité</th><th>Fréquence</th><th>Durée</th></tr></thead><tbody>");
        for (Prescription prescription : prescriptions) {
            html.append("<tr><td>").append(HtmlEscaper.escapeText(prescription.nomMedicamentSnapshot()))
                    .append("</td><td>").append(prescription.quantite())
                    .append("</td><td>").append(HtmlEscaper.escapeText(prescription.frequence()))
                    .append("</td><td>").append(prescription.dureeJours()).append(" jours</td></tr>");
        }
        html.append("</tbody></table><p class=\"signature\">Signature du médecin</p></body></html>");
        return new PrintDocument("Ordonnance " + ordonnance.id(), html.toString());
    }

    private String formatDate(LocalDateTime value, DateTimeFormatter formatter) {
        return value == null ? "—" : formatter.format(value);
    }

    private Ordonnance requireOrdonnance(Long ordonnanceId) {
        if (ordonnanceId == null) throw new ServiceException("L'ordonnance est obligatoire");
        Ordonnance ordonnance = ordonnanceRepo.findById(ordonnanceId);
        if (ordonnance == null) throw new ServiceException("L'ordonnance est introuvable");
        return ordonnance;
    }

    private Ordonnance requireDraft(Long ordonnanceId) {
        Ordonnance ordonnance = requireOrdonnance(ordonnanceId);
        if (ordonnance.statut() != OrdonnanceStatut.BROUILLON) {
            throw new ServiceException("Une ordonnance émise ne peut plus être modifiée");
        }
        return ordonnance;
    }

    private void requireDoctor() {
        var principal = SessionManager.getSession();
        if (principal == null || principal.role() != RoleType.MEDECIN
                || principal.privileges() == null || !principal.privileges().contains("CLINICAL_WRITE")) {
            throw new ServiceException("Cette action est réservée au médecin");
        }
    }
}
