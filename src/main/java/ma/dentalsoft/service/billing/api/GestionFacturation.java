package ma.dentalsoft.service.billing.api;

import ma.dentalsoft.domain.billing.FactureEnregistree;
import ma.dentalsoft.domain.billing.LigneFacture;
import ma.dentalsoft.domain.billing.Paiement;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface GestionFacturation extends FactureService, SituationPatientService, PaiementService {
    ma.dentalsoft.domain.printing.PrintDocument document(long facture, Long paiement);
    long creer(long consultation);
    void valider(long facture);
    void annuler(long facture, String motif);
    Paiement encaisser(long facture, BigDecimal montant, Paiement.Mode mode, String reference);
    List<FactureEnregistree> lister(Long patient, boolean impayees, int page);
    List<LigneFacture> lignes(long facture);
    List<Paiement> historique(long facture);
    SituationFinanciereDTO getSituation(long patient);
    BigDecimal sumByPeriod(LocalDateTime debutInclus, LocalDateTime finExclue);
}
