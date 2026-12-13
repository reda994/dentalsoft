package ma.dentalsoft.repository.mySql.medicaments;

import ma.dentalsoft.domain.medicaments.Medicament;
import ma.dentalsoft.repository.api.medicaments.MedicamentRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.shared.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MedicamentRepoImpl implements MedicamentRepo {
    private final Connection connection;

    public MedicamentRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Medicament> findAll() {
        String sql = "SELECT id_medicament, nom, forme, principe_actif, actif "
                + "FROM medicaments ORDER BY nom";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false);
             ResultSet resultSet = statement.executeQuery()) {
            List<Medicament> medicaments = new ArrayList<>();
            while (resultSet.next()) medicaments.add(map(resultSet));
            return medicaments;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant le chargement des médicaments", e);
        }
    }

    @Override
    public Medicament save(Medicament medicament) {
        String sql = "INSERT INTO medicaments (nom, forme, principe_actif, actif) VALUES (?, ?, ?, TRUE)";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(
                connection, sql, true,
                medicament.nom(), medicament.forme(), medicament.principeActif())) {
            if (statement.executeUpdate() == 0) {
                throw new RepositoryException("Le médicament n'a pas été ajouté");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new RepositoryException("MySQL n'a retourné aucun identifiant de médicament");
                return new Medicament(keys.getLong(1), medicament.nom(), medicament.forme(),
                        medicament.principeActif(), true);
            }
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'ajout du médicament", e);
        }
    }

    @Override
    public boolean update(Medicament medicament) {
        String sql = "UPDATE medicaments SET nom = ?, forme = ?, principe_actif = ? "
                + "WHERE id_medicament = ? AND actif = TRUE";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(
                connection, sql, false,
                medicament.nom(), medicament.forme(), medicament.principeActif(), medicament.id())) {
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification du médicament", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la modification du médicament", e);
        }
    }

    @Override
    public boolean deactivate(Long id) {
        String sql = "UPDATE medicaments SET actif = FALSE WHERE id_medicament = ? AND actif = TRUE";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, id)) {
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Désactivation du médicament", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la désactivation du médicament", e);
        }
    }

    private Medicament map(ResultSet resultSet) throws SQLException {
        return new Medicament(resultSet.getLong("id_medicament"), resultSet.getString("nom"),
                resultSet.getString("forme"), resultSet.getString("principe_actif"),
                resultSet.getBoolean("actif"));
    }
}
