package ma.dentalsoft.repository.mySql.clinical;

import ma.dentalsoft.domain.clinical.Acte;
import ma.dentalsoft.repository.api.clinical.ActeRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.shared.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ActeRepoImpl implements ActeRepo {
    private static final String COLUMNS = "id_acte, libelle, categorie, prix_base, actif";
    private final Connection connection;

    public ActeRepoImpl(Connection connection) {
        if (connection == null) throw new IllegalArgumentException("La connexion JDBC est obligatoire");
        this.connection = connection;
    }

    @Override
    public Acte save(Acte acte) {
        validate(acte);
        String sql = "INSERT INTO actes (libelle, categorie, prix_base, actif) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, true,
                acte.getLibelle().trim(), acte.getCategorie().trim(), acte.getPrixBase(), acte.isActif())) {
            if (statement.executeUpdate() != 1) throw new RepositoryException("L'acte n'a pas été créé");
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new RepositoryException("MySQL n'a retourné aucun identifiant d'acte");
                acte.setIdActe(keys.getLong(1));
            }
            return acte;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la création de l'acte", e);
        }
    }

    @Override
    public boolean update(Acte acte) {
        validate(acte);
        if (acte.getIdActe() == null) return false;
        String sql = "UPDATE actes SET libelle = ?, categorie = ?, prix_base = ?, actif = ? WHERE id_acte = ?";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false,
                acte.getLibelle().trim(), acte.getCategorie().trim(), acte.getPrixBase(), acte.isActif(), acte.getIdActe())) {
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la modification de l'acte", e);
        }
    }

    @Override
    public Optional<Acte> findById(Long id) {
        if (id == null) return Optional.empty();
        return find("SELECT " + COLUMNS + " FROM actes WHERE id_acte = ?", id).stream().findFirst();
    }

    @Override
    public List<Acte> findAll() {
        return find("SELECT " + COLUMNS + " FROM actes ORDER BY categorie, libelle, id_acte");
    }

    @Override
    public List<Acte> findActive() {
        return find("SELECT " + COLUMNS + " FROM actes WHERE actif = TRUE ORDER BY categorie, libelle, id_acte");
    }

    @Override
    public boolean deactivateById(Long id) {
        if (id == null) return false;
        String sql = "UPDATE actes SET actif = FALSE WHERE id_acte = ? AND actif = TRUE";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, id)) {
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la désactivation de l'acte " + id, e);
        }
    }

    private List<Acte> find(String sql, Object... parameters) {
        List<Acte> actes = new ArrayList<>();
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                actes.add(new Acte(rows.getLong("id_acte"), rows.getString("libelle"),
                        rows.getString("categorie"), rows.getBigDecimal("prix_base"), rows.getBoolean("actif")));
            }
            return actes;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture du catalogue des actes", e);
        }
    }

    private static void validate(Acte acte) {
        if (acte == null) throw new IllegalArgumentException("L'acte est obligatoire");
        if (acte.getLibelle() == null || acte.getLibelle().isBlank())
            throw new IllegalArgumentException("Le libellé de l'acte est obligatoire");
        if (acte.getCategorie() == null || acte.getCategorie().isBlank())
            throw new IllegalArgumentException("La catégorie de l'acte est obligatoire");
        if (acte.getPrixBase() == null || acte.getPrixBase().signum() < 0)
            throw new IllegalArgumentException("Le tarif doit être positif ou nul");
        acte.setPrixBase(acte.getPrixBase().setScale(2, java.math.RoundingMode.HALF_UP));
    }
}
