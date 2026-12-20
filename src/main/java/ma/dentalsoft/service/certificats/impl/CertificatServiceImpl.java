package ma.dentalsoft.service.certificats.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.certificats.Certificat;
import ma.dentalsoft.domain.certificats.CertificatStatut;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.printing.PrintDocument;
import ma.dentalsoft.dto.clinical.ConsultationDTO;
import ma.dentalsoft.repository.api.certificats.CertificatRepo;
import ma.dentalsoft.service.certificats.api.CertificatService;
import ma.dentalsoft.service.ordonnances.api.ConsultationLookup;
import ma.dentalsoft.service.printing.HtmlEscaper;
import ma.dentalsoft.service.shared.ServiceException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class CertificatServiceImpl implements CertificatService {
    private final CertificatRepo certificatRepo;
    private final ConsultationLookup consultationLookup;

    public CertificatServiceImpl(CertificatRepo certificatRepo, ConsultationLookup consultationLookup) {
        this.certificatRepo = certificatRepo;
        this.consultationLookup = consultationLookup;
    }

    @Override
    public List<Certificat> findAll() {
        requireDoctor();
        return certificatRepo.findAll();
    }

    @Override
    public List<ConsultationDTO> findValidatedConsultationsForPatient(Long patientId) {
        requireDoctor();
        return consultationLookup.findValidatedForPatient(patientId);
    }

    @Override
    public Certificat createDraft(Long consultationId, LocalDate dateDebut, LocalDate dateFin, String motif) {
        requireDoctor();
        if (!consultationLookup.exists(consultationId)) {
            throw new ServiceException("La consultation indiquée est introuvable");
        }
        validatePeriod(dateDebut, dateFin);
        return certificatRepo.createDraft(consultationId, dateDebut, dateFin, cleanMotif(motif));
    }

    @Override
    public Certificat createDraftForPatient(Long patientId, Long consultationId, LocalDate dateDebut,
                                            LocalDate dateFin, String motif) {
        requireDoctor();
        if (!consultationLookup.belongsToPatientAndIsValidated(consultationId, patientId))
            throw new ServiceException("La consultation sélectionnée n'appartient pas au patient ou n'est pas validée");
        return createDraft(consultationId, dateDebut, dateFin, motif);
    }

    @Override
    public void updateDraft(Long id, LocalDate dateDebut, LocalDate dateFin, String motif) {
        requireDoctor();
        Certificat certificat = requireDraft(id);
        validatePeriod(dateDebut, dateFin);
        if (!certificatRepo.updateDraft(certificat.id(), dateDebut, dateFin, cleanMotif(motif))) {
            throw new ServiceException("Le certificat est introuvable ou déjà émis");
        }
    }

    @Override
    public Certificat emit(Long id) {
        requireDoctor();
        Certificat certificat = requireDraft(id);
        validatePeriod(certificat.dateDebut(), certificat.dateFin());
        if (!certificatRepo.markIssued(id, LocalDateTime.now())) {
            throw new ServiceException("Le certificat n'a pas pu être émis");
        }
        return certificatRepo.findById(id);
    }

    @Override
    public PrintDocument preparePrint(Long id) {
        requireDoctor();
        Certificat certificat = requireCertificat(id);
        if (certificat.statut() != CertificatStatut.EMIS) {
            throw new ServiceException("Seul un certificat émis peut être imprimé");
        }
        validatePeriod(certificat.dateDebut(), certificat.dateFin());
        long dureeJours = ChronoUnit.DAYS.between(certificat.dateDebut(), certificat.dateFin()) + 1;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String html = """
                <!DOCTYPE html>
                <html lang="fr"><head><meta charset="UTF-8"><style>
                  body { font-family: Arial, sans-serif; color: #182c3e; margin: 32px; }
                  h1 { color: #0b2f59; text-align: center; margin-bottom: 32px; }
                  p { line-height: 1.6; }
                  .signature { margin-top: 64px; text-align: right; }
                </style></head><body>
                <h1>Certificat médical</h1>
                <p>Je soussigné(e), <strong>%s</strong>, certifie que <strong>%s</strong>
                bénéficie d'une période d'arrêt couvrant la période du
                <strong>%s</strong> au <strong>%s</strong>, soit <strong>%d jour(s)</strong>.</p>
                <p><strong>Motif :</strong> %s</p>
                <p><strong>Référence :</strong> certificat n° %s — consultation n° %s</p>
                <p><strong>Date d'émission :</strong> %s</p>
                <p class="signature">Signature et cachet du médecin</p>
                </body></html>
                """.formatted(
                HtmlEscaper.escapeText(certificat.medecinNomComplet()),
                HtmlEscaper.escapeText(certificat.patientNomComplet()),
                HtmlEscaper.escapeText(formatter.format(certificat.dateDebut())),
                HtmlEscaper.escapeText(formatter.format(certificat.dateFin())),
                dureeJours,
                HtmlEscaper.escapeText(certificat.motif() == null || certificat.motif().isBlank()
                        ? "Non renseigné" : certificat.motif()),
                HtmlEscaper.escapeText(String.valueOf(certificat.id())),
                HtmlEscaper.escapeText(String.valueOf(certificat.consultationId())),
                HtmlEscaper.escapeText(certificat.dateEmission() == null ? "—"
                        : DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").format(certificat.dateEmission())));
        return new PrintDocument("Certificat médical " + certificat.id(), html);
    }

    private Certificat requireCertificat(Long id) {
        if (id == null) throw new ServiceException("Le certificat est obligatoire");
        Certificat certificat = certificatRepo.findById(id);
        if (certificat == null) throw new ServiceException("Le certificat est introuvable");
        return certificat;
    }

    private Certificat requireDraft(Long id) {
        Certificat certificat = requireCertificat(id);
        if (certificat.statut() != CertificatStatut.BROUILLON) {
            throw new ServiceException("Un certificat émis ne peut plus être modifié");
        }
        return certificat;
    }

    private void validatePeriod(LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut == null || dateFin == null) throw new ServiceException("Les dates de début et de fin sont obligatoires");
        if (dateFin.isBefore(dateDebut)) throw new ServiceException("La date de fin doit être égale ou postérieure à la date de début");
    }

    private String cleanMotif(String motif) {
        if (motif == null || motif.isBlank()) throw new ServiceException("Le motif du certificat est obligatoire");
        String clean = motif.trim();
        if (clean.length() > 500) throw new ServiceException("Le motif ne peut pas dépasser 500 caractères");
        return clean;
    }

    private void requireDoctor() {
        var principal = SessionManager.getSession();
        if (principal == null || principal.role() != RoleType.MEDECIN
                || principal.privileges() == null || !principal.privileges().contains("CLINICAL_WRITE")) {
            throw new ServiceException("Cette action est réservée au médecin");
        }
    }
}
