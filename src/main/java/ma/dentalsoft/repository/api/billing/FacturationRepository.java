package ma.dentalsoft.repository.api.billing;

import ma.dentalsoft.domain.billing.*;
import ma.dentalsoft.service.billing.api.SituationFinanciereDTO;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FacturationRepository {
    boolean verrouillerConsultationValidee(long consultation) throws SQLException;
    List<LigneFacture> interventions(long consultation) throws SQLException;
    long creer(Facture facture, String numero) throws SQLException;
    FactureEnregistree facture(long id, boolean verrouiller) throws SQLException;
    void valider(long id) throws SQLException;
    void annuler(long id, String motif) throws SQLException;
    List<FactureEnregistree> lister(Long patient, boolean impayees, long offset) throws SQLException;
    List<LigneFacture> lignes(long facture) throws SQLException;
    List<Paiement> historique(long facture) throws SQLException;
    Optional<Paiement> paiement(String reference) throws SQLException;
    void encaisser(long facture, long auteur, String reference, BigDecimal montant, Paiement.Mode mode) throws SQLException;
    SituationFinanciereDTO situation(long patient) throws SQLException;
    BigDecimal recettes(LocalDateTime debut, LocalDateTime fin) throws SQLException;
}
