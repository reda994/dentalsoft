package ma.dentalsoft.repository.mySql.certificats;

import ma.dentalsoft.domain.certificats.Certificat;
import ma.dentalsoft.domain.certificats.CertificatStatut;
import ma.dentalsoft.repository.api.certificats.CertificatRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.shared.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CertificatRepoImpl implements CertificatRepo {
    private static final String SELECT_CERTIFICAT = "SELECT c.id_certificat, c.id_consultation, "
            + "c.date_debut, c.date_fin, c.motif, c.date_creation, c.date_emission, c.statut, "
            + "p.nom AS patient_nom, p.prenom AS patient_prenom, "
            + "u.nom AS medecin_nom, u.prenom AS medecin_prenom "
            + "FROM certificats c "
            + "JOIN consultations co ON co.id_consultation = c.id_consultation "
            + "JOIN dossiers_medicaux d ON d.id_dossier = co.id_dossier "
            + "JOIN patients p ON p.id_patient = d.id_patient "
            + "JOIN medecins m ON m.id_utilisateur = co.id_medecin "
            + "JOIN utilisateurs u ON u.id_utilisateur = m.id_utilisateur ";
    private final Connection connection;

    public CertificatRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Certificat> findAll() {
        String sql = SELECT_CERTIFICAT + "ORDER BY c.date_creation DESC, c.id_certificat DESC";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false);
             ResultSet resultSet = statement.executeQuery()) {
            List<Certificat> certificats = new ArrayList<>();
            while (resultSet.next()) certificats.add(map(resultSet));
            return certificats;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant le chargement des certificats", e);
        }
    }

    @Override
    public Certificat findById(Long id) {
        if (id == null) return null;
        String sql = SELECT_CERTIFICAT + "WHERE c.id_certificat = ?";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, id);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? map(resultSet) : null;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la recherche du certificat", e);
        }
    }

    @Override
    public Certificat createDraft(Long consultationId, LocalDate dateDebut, LocalDate dateFin, String motif) {
        String sql = "INSERT INTO certificats (id_consultation, date_debut, date_fin, motif, statut) "
                + "VALUES (?, ?, ?, ?, 'BROUILLON')";
        Long certificatId;
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, true,
                consultationId, java.sql.Date.valueOf(dateDebut), java.sql.Date.valueOf(dateFin), motif)) {
            if (statement.executeUpdate() == 0) {
                throw new RepositoryException("Le certificat brouillon n'a pas été créé");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new RepositoryException("MySQL n'a retourné aucun identifiant de certificat");
                certificatId = keys.getLong(1);
            }
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la création du certificat", e);
        }
        return findById(certificatId);
    }

    @Override
    public boolean updateDraft(Long id, LocalDate dateDebut, LocalDate dateFin, String motif) {
        String sql = "UPDATE certificats SET date_debut = ?, date_fin = ?, motif = ? "
                + "WHERE id_certificat = ? AND statut = 'BROUILLON'";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false,
                java.sql.Date.valueOf(dateDebut), java.sql.Date.valueOf(dateFin), motif, id)) {
            if (statement.executeUpdate() > 0) return true;
            return isDraft(id);
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la modification du certificat", e);
        }
    }

    @Override
    public boolean markIssued(Long id, LocalDateTime dateEmission) {
        String sql = "UPDATE certificats SET statut = 'EMIS', date_emission = ? "
                + "WHERE id_certificat = ? AND statut = 'BROUILLON'";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false,
                Timestamp.valueOf(dateEmission), id)) {
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Émission du certificat", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'émission du certificat", e);
        }
    }

    private boolean isDraft(Long id) throws SQLException {
        String sql = "SELECT 1 FROM certificats WHERE id_certificat = ? AND statut = 'BROUILLON'";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, id);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next();
        }
    }

    private Certificat map(ResultSet resultSet) throws SQLException {
        Timestamp creation = resultSet.getTimestamp("date_creation");
        Timestamp emission = resultSet.getTimestamp("date_emission");
        return new Certificat(resultSet.getLong("id_certificat"), resultSet.getLong("id_consultation"),
                fullName(resultSet.getString("patient_prenom"), resultSet.getString("patient_nom")),
                fullName(resultSet.getString("medecin_prenom"), resultSet.getString("medecin_nom")),
                resultSet.getDate("date_debut").toLocalDate(), resultSet.getDate("date_fin").toLocalDate(),
                resultSet.getString("motif"), creation == null ? null : creation.toLocalDateTime(),
                emission == null ? null : emission.toLocalDateTime(),
                CertificatStatut.valueOf(resultSet.getString("statut")));
    }

    private String fullName(String firstName, String lastName) {
        return ((firstName == null ? "" : firstName.trim()) + " "
                + (lastName == null ? "" : lastName.trim())).trim();
    }
}
