
package ma.dentalsoft.repository.mySql.clinical;

import ma.dentalsoft.domain.clinical.Intervention;
import ma.dentalsoft.dto.clinical.ActeCategoryStatisticDTO;
import ma.dentalsoft.repository.api.clinical.InterventionRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.shared.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InterventionRepoImpl implements InterventionRepo {
    private static final String COLUMNS = "id_intervention, id_consultation, id_acte, "
            + "libelle_acte_snapshot, dent, quantite, prix_unitaire";
    private final Connection connection;

    public InterventionRepoImpl(Connection connection) {
        if (connection == null) throw new IllegalArgumentException("La connexion JDBC est obligatoire");
        this.connection = connection;
    }

    @Override
    public Intervention save(Intervention intervention) {
        validate(intervention);
        if (intervention.getIdIntervention() != null) {
            if (!update(intervention)) throw new RepositoryException("Intervention introuvable ou déjà facturée");
            return intervention;
        }

        String sql = "INSERT INTO interventions (id_consultation, id_acte, libelle_acte_snapshot, "
                + "dent, quantite, prix_unitaire) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, true,
                intervention.getIdConsultation(), intervention.getIdActe(), intervention.getLibelleActeSnapshot(),
                intervention.getDent(), intervention.getQuantite(), intervention.getPrixUnitaire())) {
            if (statement.executeUpdate() != 1) throw new RepositoryException("L'intervention n'a pas été créée");
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new RepositoryException("MySQL n'a retourné aucun identifiant d'intervention");
                intervention.setIdIntervention(keys.getLong(1));
            }
            return intervention;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la création de l'intervention", e);
        }
    }

    public boolean update(Intervention intervention) {
        validate(intervention);
        if (intervention.getIdIntervention() == null) return false;
        String sql = "UPDATE interventions AS i SET id_consultation = ?, id_acte = ?, "
                + "libelle_acte_snapshot = ?, dent = ?, quantite = ?, prix_unitaire = ? "
                + "WHERE i.id_intervention = ? AND NOT EXISTS (SELECT 1 FROM factures f "
                + "WHERE f.id_consultation = i.id_consultation AND f.statut <> 'ANNULEE')";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false,
                intervention.getIdConsultation(), intervention.getIdActe(), intervention.getLibelleActeSnapshot(),
                intervention.getDent(), intervention.getQuantite(), intervention.getPrixUnitaire(),
                intervention.getIdIntervention())) {
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la modification de l'intervention", e);
        }
    }

    @Override
    public Optional<Intervention> findById(Long id) {
        if (id == null) return Optional.empty();
        return find("SELECT " + COLUMNS + " FROM interventions WHERE id_intervention = ?", id)
                .stream().findFirst();
    }

    @Override
    public List<Intervention> findByConsultationId(Long idConsultation) {
        if (idConsultation == null) return List.of();
        return find("SELECT " + COLUMNS + " FROM interventions WHERE id_consultation = ? ORDER BY id_intervention",
                idConsultation);
    }

    @Override
    public boolean deleteById(Long id) {
        if (id == null) return false;
        String sql = "DELETE i FROM interventions AS i WHERE i.id_intervention = ? AND NOT EXISTS "
                + "(SELECT 1 FROM factures f WHERE f.id_consultation = i.id_consultation AND f.statut <> 'ANNULEE')";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, id)) {
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la suppression de l'intervention " + id, e);
        }
    }

    @Override
    public List<ActeCategoryStatisticDTO> statisticsByActCategory() {
        String sql = "SELECT a.categorie, COUNT(i.id_intervention) AS nombre_interventions, "
                + "COALESCE(SUM(i.quantite), 0) AS quantite_totale, "
                + "COALESCE(SUM(i.quantite * i.prix_unitaire), 0.00) AS montant_total "
                + "FROM actes a LEFT JOIN interventions i ON i.id_acte = a.id_acte "
                + "AND i.id_consultation IN (SELECT id_consultation FROM consultations WHERE statut = 'VALIDEE') "
                + "GROUP BY a.categorie ORDER BY a.categorie";
        List<ActeCategoryStatisticDTO> statistics = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                statistics.add(new ActeCategoryStatisticDTO(rows.getString("categorie"),
                        rows.getLong("nombre_interventions"), rows.getLong("quantite_totale"),
                        rows.getBigDecimal("montant_total")));
            }
            return statistics;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur de calcul des statistiques par catégorie d'acte", e);
        }
    }

    @Override
    public List<ActeCategoryStatisticDTO> statisticsByActCategoryForDossier(Long idDossier) {
        if (idDossier == null || idDossier <= 0)
            throw new IllegalArgumentException("Un identifiant de dossier valide est obligatoire");
        String sql = "SELECT a.categorie, COUNT(i.id_intervention) AS nombre_interventions, "
                + "COALESCE(SUM(i.quantite), 0) AS quantite_totale, "
                + "COALESCE(SUM(i.quantite * i.prix_unitaire), 0.00) AS montant_total "
                + "FROM dossiers_medicaux d CROSS JOIN actes a "
                + "LEFT JOIN consultations c ON c.id_dossier = d.id_dossier AND c.statut = 'VALIDEE' "
                + "LEFT JOIN interventions i ON i.id_consultation = c.id_consultation AND i.id_acte = a.id_acte "
                + "WHERE d.id_dossier = ? "
                + "GROUP BY a.categorie ORDER BY a.categorie";
        List<ActeCategoryStatisticDTO> statistics = new ArrayList<>();
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, idDossier);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                statistics.add(new ActeCategoryStatisticDTO(rows.getString("categorie"),
                        rows.getLong("nombre_interventions"), rows.getLong("quantite_totale"),
                        rows.getBigDecimal("montant_total")));
            }
            return statistics;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur de calcul des statistiques par dossier médical", e);
        }
    }

    private List<Intervention> find(String sql, Object... parameters) {
        List<Intervention> interventions = new ArrayList<>();
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                Intervention intervention = new Intervention();
                intervention.setIdIntervention(rows.getLong("id_intervention"));
                intervention.setIdConsultation(rows.getLong("id_consultation"));
                intervention.setIdActe(rows.getLong("id_acte"));
                intervention.setLibelleActeSnapshot(rows.getString("libelle_acte_snapshot"));
                intervention.setDent(rows.getString("dent"));
                intervention.setQuantite(rows.getInt("quantite"));
                intervention.setPrixUnitaire(rows.getBigDecimal("prix_unitaire"));
                interventions.add(intervention);
            }
            return interventions;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des interventions", e);
        }
    }

    private static void validate(Intervention intervention) {
        if (intervention == null) throw new IllegalArgumentException("L'intervention est obligatoire");
        if (intervention.getIdConsultation() == null || intervention.getIdActe() == null)
            throw new IllegalArgumentException("La consultation et l'acte sont obligatoires");
        if (intervention.getLibelleActeSnapshot() == null || intervention.getLibelleActeSnapshot().isBlank())
            throw new IllegalArgumentException("Le libellé figé de l'acte est obligatoire");
        if (intervention.getQuantite() <= 0) throw new IllegalArgumentException("La quantité doit être positive");
        if (intervention.getPrixUnitaire() == null || intervention.getPrixUnitaire().signum() < 0)
            throw new IllegalArgumentException("Le prix unitaire doit être positif ou nul");
        intervention.setPrixUnitaire(intervention.getPrixUnitaire().setScale(2, RoundingMode.HALF_UP));
    }
}
