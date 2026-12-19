package ma.dentalsoft.repository.mySql.clinical;

import ma.dentalsoft.domain.clinical.Consultation;
import ma.dentalsoft.repository.api.clinical.ConsultationRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.shared.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ConsultationRepoImpl implements ConsultationRepo {
    private static final String COLUMNS = "id_consultation, id_dossier, id_medecin, id_rdv, "
            + "date_consultation, observation, statut";
    private final Connection connection;

    public ConsultationRepoImpl(Connection connection) {
        if (connection == null) throw new IllegalArgumentException("La connexion JDBC est obligatoire");
        this.connection = connection;
    }

    @Override
    public Consultation save(Consultation consultation) {
        validate(consultation);
        String sql = "INSERT INTO consultations (id_dossier, id_medecin, id_rdv, date_consultation, "
                + "observation, statut) VALUES (?, ?, ?, ?, ?, 'BROUILLON')";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, true,
                consultation.getIdDossier(), consultation.getIdMedecin(), consultation.getIdRdv(),
                Timestamp.valueOf(consultation.getDateConsultation()), consultation.getObservation())) {
            if (statement.executeUpdate() != 1) throw new RepositoryException("La consultation n'a pas été créée");
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new RepositoryException("MySQL n'a retourné aucun identifiant de consultation");
                consultation.setIdConsultation(keys.getLong(1));
            }
            consultation.setStatut("BROUILLON");
            return consultation;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la création de la consultation", e);
        }
    }

    @Override
    public boolean update(Consultation consultation) {
        validate(consultation);
        if (consultation.getIdConsultation() == null) return false;
        String sql = "UPDATE consultations SET id_dossier = ?, id_medecin = ?, id_rdv = ?, "
                + "date_consultation = ?, observation = ? WHERE id_consultation = ? AND statut = 'BROUILLON'";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false,
                consultation.getIdDossier(), consultation.getIdMedecin(), consultation.getIdRdv(),
                Timestamp.valueOf(consultation.getDateConsultation()), consultation.getObservation(),
                consultation.getIdConsultation())) {
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la modification de la consultation", e);
        }
    }

    @Override
    public Optional<Consultation> findById(Long id) {
        if (id == null) return Optional.empty();
        return find("SELECT " + COLUMNS + " FROM consultations WHERE id_consultation = ?", id)
                .stream().findFirst();
    }

    @Override
    public Optional<Long> findPatientIdByDossierId(Long idDossier) {
        if (idDossier == null) return Optional.empty();
        String sql = "SELECT id_patient FROM dossiers_medicaux WHERE id_dossier = ?";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, idDossier);
             ResultSet row = statement.executeQuery()) {
            return row.next() ? Optional.of(row.getLong("id_patient")) : Optional.empty();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la recherche du patient lié au dossier", e);
        }
    }

    @Override
    public List<Consultation> findAll() {
        return find("SELECT " + COLUMNS + " FROM consultations ORDER BY date_consultation DESC, id_consultation DESC");
    }

    @Override
    public List<Consultation> findValidated() {
        return find("SELECT " + COLUMNS + " FROM consultations WHERE statut = 'VALIDEE' "
                + "ORDER BY date_consultation DESC, id_consultation DESC");
    }

    @Override
    public List<Consultation> findValidatedByPatientId(long patientId) {
        return find("SELECT c." + COLUMNS.replace(", ", ", c.") + " FROM consultations c "
                + "JOIN dossiers_medicaux d ON d.id_dossier = c.id_dossier "
                + "WHERE d.id_patient = ? AND c.statut = 'VALIDEE' "
                + "ORDER BY c.date_consultation DESC, c.id_consultation DESC", patientId);
    }

    @Override
    public boolean validateById(Long id) {
        if (id == null) return false;
        String sql = "UPDATE consultations SET statut = 'VALIDEE' WHERE id_consultation = ? AND statut = 'BROUILLON'";
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, id)) {
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la validation de la consultation " + id, e);
        }
    }

    private List<Consultation> find(String sql, Object... parameters) {
        List<Consultation> consultations = new ArrayList<>();
        try (PreparedStatement statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                Timestamp date = rows.getTimestamp("date_consultation");
                Consultation consultation = new Consultation();
                consultation.setIdConsultation(rows.getLong("id_consultation"));
                consultation.setIdDossier(rows.getLong("id_dossier"));
                consultation.setIdMedecin(rows.getLong("id_medecin"));
                long idRdv = rows.getLong("id_rdv");
                consultation.setIdRdv(rows.wasNull() ? null : idRdv);
                consultation.setDateConsultation(date == null ? null : date.toLocalDateTime());
                consultation.setObservation(rows.getString("observation"));
                consultation.setStatut(rows.getString("statut"));
                consultations.add(consultation);
            }
            return consultations;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des consultations", e);
        }
    }

    private static void validate(Consultation consultation) {
        if (consultation == null) throw new IllegalArgumentException("La consultation est obligatoire");
        if (consultation.getIdDossier() == null || consultation.getIdMedecin() == null)
            throw new IllegalArgumentException("Le dossier médical et le médecin sont obligatoires");
        if (consultation.getDateConsultation() == null)
            throw new IllegalArgumentException("La date de consultation est obligatoire");
    }
}
