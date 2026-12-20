package ma.dentalsoft.repository.jdbc.billing;

import ma.dentalsoft.domain.billing.*;
import ma.dentalsoft.repository.api.billing.FacturationRepository;
import ma.dentalsoft.service.billing.api.SituationFinanciereDTO;
import ma.dentalsoft.service.shared.exception.ServiceException;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class FacturationJdbc implements FacturationRepository {
    private static final String FACTURES = """
            SELECT f.*, d.id_patient, CONCAT(p.prenom, ' ', p.nom) AS patient,
                   COALESCE((SELECT SUM(m.montant) FROM paiements m WHERE m.id_facture=f.id_facture), 0) AS paye
            FROM factures f JOIN consultations c ON c.id_consultation=f.id_consultation
            JOIN dossiers_medicaux d ON d.id_dossier=c.id_dossier
            JOIN patients p ON p.id_patient=d.id_patient
            """;
    private final Connection connection;

    public FacturationJdbc(Connection connection) {
        this.connection = java.util.Objects.requireNonNull(connection);
    }

    @Override
    public boolean verrouillerConsultationValidee(long consultation) throws SQLException {
        try (var ps = requete("SELECT statut FROM consultations WHERE id_consultation=? FOR UPDATE", consultation);
             var rs = ps.executeQuery()) {
            return rs.next() && "VALIDEE".equals(rs.getString(1));
        }
    }

    @Override
    public List<LigneFacture> interventions(long consultation) throws SQLException {
        return lireLignes("""
                SELECT libelle_acte_snapshot, quantite, prix_unitaire FROM interventions
                WHERE id_consultation=? ORDER BY id_intervention FOR UPDATE
                """, consultation);
    }

    @Override
    public long creer(Facture facture, String numero) throws SQLException {
        long id;
        try (var ps = connection.prepareStatement(
                "INSERT INTO factures(id_consultation, numero, total) VALUES (?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, facture.idConsultation());
            ps.setString(2, numero);
            ps.setBigDecimal(3, facture.total());
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (!rs.next()) throw new SQLException("Identifiant de facture absent.");
                id = rs.getLong(1);
            }
        }
        try (var ps = connection.prepareStatement("""
                INSERT INTO lignes_facture(id_facture, libelle, quantite, prix_unitaire) VALUES (?,?,?,?)
                """)) {
            for (var ligne : facture.lignes()) {
                ps.setLong(1, id);
                ps.setString(2, ligne.libelle());
                ps.setInt(3, ligne.quantite());
                ps.setBigDecimal(4, ligne.prixUnitaire());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        return id;
    }

    @Override
    public FactureEnregistree facture(long id, boolean verrouiller) throws SQLException {
        if (verrouiller) {
            try (var ps = requete("SELECT id_facture FROM factures WHERE id_facture=? FOR UPDATE", id);
                 var rs = ps.executeQuery()) {
                if (!rs.next()) throw new ServiceException("Facture introuvable.");
            }
        }
        try (var ps = requete(FACTURES + " WHERE f.id_facture=?", id); var rs = ps.executeQuery()) {
            if (!rs.next()) throw new ServiceException("Facture introuvable.");
            return lireFacture(rs);
        }
    }

    @Override
    public void valider(long id) throws SQLException {
        modifier("UPDATE factures SET statut='VALIDEE', date_validation=CURRENT_TIMESTAMP WHERE id_facture=?", id);
    }

    @Override
    public void annuler(long id, String motif) throws SQLException {
        modifier("UPDATE factures SET statut='ANNULEE', motif_annulation=? WHERE id_facture=?", motif, id);
    }

    @Override
    public List<FactureEnregistree> lister(Long patient, boolean impayees, long offset) throws SQLException {
        String sql = "SELECT * FROM (" + FACTURES + ") vue WHERE 1=1"
                + (patient == null ? "" : " AND id_patient=?")
                + (impayees ? " AND statut='VALIDEE' AND paye<total" : "")
                + " ORDER BY date_facture DESC, id_facture DESC LIMIT 50 OFFSET ?";
        var factures = new ArrayList<FactureEnregistree>();
        try (var ps = patient == null ? requete(sql, offset) : requete(sql, patient, offset);
             var rs = ps.executeQuery()) {
            while (rs.next()) factures.add(lireFacture(rs));
        }
        return List.copyOf(factures);
    }

    @Override
    public List<LigneFacture> lignes(long facture) throws SQLException {
        return lireLignes("SELECT libelle, quantite, prix_unitaire FROM lignes_facture WHERE id_facture=? ORDER BY id_ligne", facture);
    }

    @Override
    public List<Paiement> historique(long facture) throws SQLException {
        var resultat = new ArrayList<Paiement>();
        try (var ps = requete("SELECT * FROM paiements WHERE id_facture=? ORDER BY date_paiement, id_paiement", facture);
             var rs = ps.executeQuery()) {
            while (rs.next()) resultat.add(lirePaiement(rs));
        }
        return List.copyOf(resultat);
    }

    @Override
    public Optional<Paiement> paiement(String reference) throws SQLException {
        try (var ps = requete("SELECT * FROM paiements WHERE reference=?", reference); var rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(lirePaiement(rs)) : Optional.empty();
        }
    }

    @Override
    public void encaisser(long facture, long auteur, String reference, BigDecimal montant, Paiement.Mode mode)
            throws SQLException {
        modifier("""
                INSERT INTO paiements(id_facture,id_auteur,reference,montant,mode_paiement) VALUES (?,?,?,?,?)
                """, facture, auteur, reference, montant, mode.name());
    }

    @Override
    public SituationFinanciereDTO situation(long patient) throws SQLException {
        String sql = """
                SELECT COALESCE(SUM(total),0), COALESCE(SUM(paye),0), COALESCE(SUM(total-paye),0),
                       SUM(CASE WHEN paye=total THEN 1 ELSE 0 END), SUM(CASE WHEN paye<total THEN 1 ELSE 0 END)
                FROM (
                """ + FACTURES + """
                WHERE d.id_patient=? AND f.statut='VALIDEE') vue
                """;
        try (var ps = requete(sql, patient); var rs = ps.executeQuery()) {
            rs.next();
            return new SituationFinanciereDTO(rs.getBigDecimal(1), rs.getBigDecimal(2),
                    rs.getBigDecimal(3), rs.getLong(4), rs.getLong(5));
        }
    }

    @Override
    public BigDecimal recettes(LocalDateTime debut, LocalDateTime fin) throws SQLException {
        try (var ps = requete("""
                SELECT COALESCE(SUM(montant),0) FROM paiements WHERE date_paiement>=? AND date_paiement<?
                """, debut, fin); var rs = ps.executeQuery()) {
            rs.next();
            return rs.getBigDecimal(1);
        }
    }

    private List<LigneFacture> lireLignes(String sql, long id) throws SQLException {
        var lignes = new ArrayList<LigneFacture>();
        try (var ps = requete(sql, id); var rs = ps.executeQuery()) {
            while (rs.next()) lignes.add(new LigneFacture(rs.getString(1), rs.getInt(2), rs.getBigDecimal(3)));
        }
        return List.copyOf(lignes);
    }

    private static FactureEnregistree lireFacture(ResultSet rs) throws SQLException {
        return new FactureEnregistree(rs.getLong("id_facture"), rs.getLong("id_consultation"),
                rs.getLong("id_patient"), rs.getString("patient"), rs.getString("numero"),
                rs.getTimestamp("date_facture").toLocalDateTime(),
                FactureEnregistree.Statut.valueOf(rs.getString("statut")), rs.getBigDecimal("total"),
                rs.getBigDecimal("paye"), rs.getString("motif_annulation"));
    }

    private static Paiement lirePaiement(ResultSet rs) throws SQLException {
        return new Paiement(rs.getLong("id_paiement"), rs.getLong("id_facture"), rs.getLong("id_auteur"),
                rs.getString("reference"), rs.getTimestamp("date_paiement").toLocalDateTime(),
                rs.getBigDecimal("montant"), Paiement.Mode.valueOf(rs.getString("mode_paiement")));
    }

    private void modifier(String sql, Object... valeurs) throws SQLException {
        try (var ps = requete(sql, valeurs)) {
            ps.executeUpdate();
        }
    }

    private PreparedStatement requete(String sql, Object... valeurs) throws SQLException {
        var ps = connection.prepareStatement(sql);
        try {
            for (int i = 0; i < valeurs.length; i++) ps.setObject(i + 1, valeurs[i]);
            return ps;
        } catch (SQLException ex) {
            try { ps.close(); } catch (SQLException fermeture) { ex.addSuppressed(fermeture); }
            throw ex;
        }
    }
}
