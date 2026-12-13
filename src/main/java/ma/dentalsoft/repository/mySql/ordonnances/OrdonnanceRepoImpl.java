package ma.dentalsoft.repository.mySql.ordonnances;

import ma.dentalsoft.domain.ordonnances.Ordonnance;
import ma.dentalsoft.domain.ordonnances.OrdonnanceStatut;
import ma.dentalsoft.domain.ordonnances.Prescription;
import ma.dentalsoft.repository.api.ordonnances.OrdonnanceRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.shared.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class OrdonnanceRepoImpl implements OrdonnanceRepo {
    private static final String SELECT_COLUMNS =
            "id_ordonnance, id_consultation, date_creation, date_emission, statut";
    private final Connection connection;

    public OrdonnanceRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Ordonnance> findAll() {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM ordonnances ORDER BY date_creation DESC, id_ordonnance DESC";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false);
             ResultSet resultSet = statement.executeQuery()) {
            List<Ordonnance> ordonnances = new ArrayList<>();
            while (resultSet.next()) ordonnances.add(mapOrdonnance(resultSet));
            return ordonnances;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant le chargement des ordonnances", e);
        }
    }

    @Override
    public Ordonnance findById(Long id) {
        return findOne("SELECT " + SELECT_COLUMNS + " FROM ordonnances WHERE id_ordonnance = ?", id);
    }

    @Override
    public Ordonnance findByIdForUpdate(Long id) {
        return findOne("SELECT " + SELECT_COLUMNS + " FROM ordonnances WHERE id_ordonnance = ? FOR UPDATE", id);
    }

    @Override
    public Ordonnance createDraft(Long consultationId) {
        String sql = "INSERT INTO ordonnances (id_consultation, statut) VALUES (?, 'BROUILLON')";
        Long ordonnanceId;
        try (PreparedStatement statement = JdbcUtil.prepareStatement(
                connection, sql, true, consultationId)) {
            if (statement.executeUpdate() == 0) {
                throw new RepositoryException("L'ordonnance brouillon n'a pas été créée");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new RepositoryException("MySQL n'a retourné aucun identifiant d'ordonnance");
                ordonnanceId = keys.getLong(1);
            }
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la création de l'ordonnance", e);
        }
        return findById(ordonnanceId);
    }

    @Override
    public List<Prescription> findPrescriptions(Long ordonnanceId) {
        String sql = "SELECT id_prescription, id_ordonnance, id_medicament, nom_medicament_snapshot, "
                + "quantite, frequence, duree_jours FROM prescriptions "
                + "WHERE id_ordonnance = ? ORDER BY id_prescription";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, ordonnanceId);
             ResultSet resultSet = statement.executeQuery()) {
            List<Prescription> prescriptions = new ArrayList<>();
            while (resultSet.next()) prescriptions.add(mapPrescription(resultSet));
            return prescriptions;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant le chargement des prescriptions", e);
        }
    }

    @Override
    public boolean addPrescription(Long ordonnanceId, Prescription prescription) {
        String sql = "INSERT INTO prescriptions (id_ordonnance, id_medicament, nom_medicament_snapshot, "
                + "quantite, frequence, duree_jours) "
                + "SELECT ?, m.id_medicament, m.nom, ?, ?, ? FROM ordonnances o "
                + "JOIN medicaments m ON m.id_medicament = ? "
                + "WHERE o.id_ordonnance = ? AND o.statut = 'BROUILLON' AND m.actif = TRUE";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false,
                ordonnanceId, prescription.quantite(), prescription.frequence(), prescription.dureeJours(),
                prescription.medicamentId(), ordonnanceId)) {
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout d'une prescription", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'ajout de la prescription", e);
        }
    }

    @Override
    public boolean removePrescription(Long ordonnanceId, Long prescriptionId) {
        String sql = "DELETE p FROM prescriptions p JOIN ordonnances o ON o.id_ordonnance = p.id_ordonnance "
                + "WHERE p.id_prescription = ? AND p.id_ordonnance = ? AND o.statut = 'BROUILLON'";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(
                connection, sql, false, prescriptionId, ordonnanceId)) {
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression d'une prescription brouillon", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant le retrait de la prescription", e);
        }
    }

    @Override
    public int freezePrescriptionNames(Long ordonnanceId) {
        String sql = "UPDATE prescriptions p JOIN medicaments m ON m.id_medicament = p.id_medicament "
                + "JOIN ordonnances o ON o.id_ordonnance = p.id_ordonnance "
                + "SET p.nom_medicament_snapshot = m.nom "
                + "WHERE p.id_ordonnance = ? AND o.statut = 'BROUILLON' AND m.actif = TRUE";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, ordonnanceId)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la copie des noms de médicaments", e);
        }
    }

    @Override
    public boolean markIssued(Long ordonnanceId, LocalDateTime dateEmission) {
        String sql = "UPDATE ordonnances SET statut = 'EMIS', date_emission = ? "
                + "WHERE id_ordonnance = ? AND statut = 'BROUILLON'";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false,
                Timestamp.valueOf(dateEmission), ordonnanceId)) {
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Émission de l'ordonnance", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'émission de l'ordonnance", e);
        }
    }

    private Ordonnance findOne(String sql, Long id) {
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, id);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? mapOrdonnance(resultSet) : null;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la recherche de l'ordonnance", e);
        }
    }

    private Ordonnance mapOrdonnance(ResultSet resultSet) throws SQLException {
        Timestamp created = resultSet.getTimestamp("date_creation");
        Timestamp issued = resultSet.getTimestamp("date_emission");
        return new Ordonnance(resultSet.getLong("id_ordonnance"), resultSet.getLong("id_consultation"),
                created == null ? null : created.toLocalDateTime(), issued == null ? null : issued.toLocalDateTime(),
                OrdonnanceStatut.valueOf(resultSet.getString("statut")));
    }

    private Prescription mapPrescription(ResultSet resultSet) throws SQLException {
        return new Prescription(resultSet.getLong("id_prescription"), resultSet.getLong("id_ordonnance"),
                resultSet.getLong("id_medicament"), resultSet.getString("nom_medicament_snapshot"),
                resultSet.getInt("quantite"), resultSet.getString("frequence"), resultSet.getInt("duree_jours"));
    }
}
