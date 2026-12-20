package ma.dentalsoft.ui.modules.certificats.controller.api;

import ma.dentalsoft.domain.certificats.Certificat;
import ma.dentalsoft.domain.printing.PrintDocument;

import java.time.LocalDate;
import java.util.List;

public interface CertificatController {
    List<Certificat> findAll();
    Certificat createDraft(Long consultationId, LocalDate dateDebut, LocalDate dateFin, String motif);
    void updateDraft(Long id, LocalDate dateDebut, LocalDate dateFin, String motif);
    Certificat emit(Long id);
    PrintDocument preparePrint(Long id);
}
