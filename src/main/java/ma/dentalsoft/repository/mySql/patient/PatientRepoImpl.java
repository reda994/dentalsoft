package ma.dentalsoft.repository.mySql.patient;

import ma.dentalsoft.domain.enums.Sexe;
import ma.dentalsoft.domain.patient.Patient;
import ma.dentalsoft.domain.patient.PatientStatistics;
import ma.dentalsoft.dto.patient.request.*;
import ma.dentalsoft.repository.api.patient.PatientRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.shared.RepositoryException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class PatientRepoImpl implements PatientRepo {
    private static final String COLUMNS = "id_patient, nom, prenom, date_naissance, sexe, cin, passeport, telephone, email, adresse, profession, groupe_sanguin, mutuelle, numero_assurance, contact_urgence_nom, contact_urgence_telephone, archive, created_at";
    private final Connection connection;

    public PatientRepoImpl(Connection connection) { this.connection = connection; }

    @Override public Patient findById(long id) { return one("SELECT " + COLUMNS + " FROM patients WHERE id_patient = ?", id); }
    @Override public Patient findByIdAndNotArchived(long id) { return one("SELECT " + COLUMNS + " FROM patients WHERE id_patient = ? AND archive = FALSE", id); }

    @Override public List<Patient> search(String query, boolean includeArchived, PatientSortField sort, SortDirection direction, int offset, int limit) {
        String sql = "SELECT " + COLUMNS + " FROM patients WHERE (? = TRUE OR archive = FALSE) AND (? = '' OR LOWER(CONCAT_WS(' ', nom, prenom, telephone, cin, passeport, email)) LIKE ? OR LOWER(CONCAT_WS(' ', prenom, nom)) LIKE ? OR CAST(id_patient AS CHAR) LIKE ?) ORDER BY " + sortColumn(sort) + " " + (direction == SortDirection.DESC ? "DESC" : "ASC") + ", id_patient ASC LIMIT ? OFFSET ?";
        String normalized = query == null ? "" : query.trim().toLowerCase();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setBoolean(1, includeArchived); ps.setString(2, normalized); ps.setString(3, "%" + normalized + "%"); ps.setString(4, "%" + normalized + "%"); ps.setString(5, "%" + normalized + "%"); ps.setInt(6, limit); ps.setInt(7, offset);
            try (ResultSet rs = ps.executeQuery()) { List<Patient> rows = new ArrayList<>(); while (rs.next()) rows.add(map(rs)); return rows; }
        } catch (SQLException e) { throw JdbcUtil.dataAccessException("Erreur de recherche des patients", e); }
    }

    @Override public long count(String query, boolean includeArchived) {
        String sql = "SELECT COUNT(*) FROM patients WHERE (? = TRUE OR archive = FALSE) AND (? = '' OR LOWER(CONCAT_WS(' ', nom, prenom, telephone, cin, passeport, email)) LIKE ? OR LOWER(CONCAT_WS(' ', prenom, nom)) LIKE ? OR CAST(id_patient AS CHAR) LIKE ?)";
        String normalized = query == null ? "" : query.trim().toLowerCase();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setBoolean(1, includeArchived); ps.setString(2, normalized); ps.setString(3, "%" + normalized + "%"); ps.setString(4, "%" + normalized + "%"); ps.setString(5, "%" + normalized + "%");
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getLong(1); }
        } catch (SQLException e) { throw JdbcUtil.dataAccessException("Erreur de comptage des patients", e); }
    }

    @Override public PatientStatistics statistics(java.time.LocalDate today) {
        String sql = "SELECT COALESCE(SUM(sexe='HOMME'),0), COALESCE(SUM(sexe='FEMME'),0), " +
                "COALESCE(SUM(date_naissance > ?),0), COUNT(*), " +
                "COALESCE(SUM(created_at >= ? AND created_at < ?),0) FROM patients";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(today.minusYears(18)));
            ps.setTimestamp(2, Timestamp.valueOf(today.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(today.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new PatientStatistics(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4), rs.getLong(5));
            }
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur de calcul des statistiques patients", e);
        }
    }

    @Override public Patient insert(Patient p) {
        String sql = "INSERT INTO patients (nom, prenom, date_naissance, sexe, cin, passeport, telephone, email, adresse, profession, groupe_sanguin, mutuelle, numero_assurance, contact_urgence_nom, contact_urgence_telephone) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, p); if (ps.executeUpdate() != 1) throw new RepositoryException("Le patient n'a pas été créé");
            try (ResultSet keys = ps.getGeneratedKeys()) { if (!keys.next()) throw new RepositoryException("Identifiant patient non retourné"); return findById(keys.getLong(1)); }
        } catch (SQLException e) { throw patientWriteException("Erreur pendant la création du patient", e); }
    }

    @Override public boolean update(Patient p) {
        String sql = "UPDATE patients SET nom=?, prenom=?, date_naissance=?, sexe=?, cin=?, passeport=?, telephone=?, email=?, adresse=?, profession=?, mutuelle=?, numero_assurance=?, contact_urgence_nom=?, contact_urgence_telephone=? WHERE id_patient=? AND archive=FALSE";
        try (PreparedStatement ps = connection.prepareStatement(sql)) { bindAdministrativeUpdate(ps, p); ps.setLong(15, p.id()); return ps.executeUpdate() == 1; }
        catch (SQLException e) { throw patientWriteException("Erreur pendant la modification du patient " + p.id(), e); }
    }

    @Override public boolean updateBloodGroup(long patientId, String bloodGroup) {
        try (PreparedStatement ps = connection.prepareStatement("UPDATE patients SET groupe_sanguin=? WHERE id_patient=? AND archive=FALSE")) {
            ps.setString(1, bloodGroup); ps.setLong(2, patientId); return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw JdbcUtil.dataAccessException("Erreur de modification des données cliniques du patient " + patientId, e); }
    }

    @Override public boolean setArchived(long id, boolean archived) {
        try (PreparedStatement ps = connection.prepareStatement("UPDATE patients SET archive=? WHERE id_patient=? AND archive<>?")) { ps.setBoolean(1, archived); ps.setLong(2, id); ps.setBoolean(3, archived); return ps.executeUpdate() == 1; }
        catch (SQLException e) { throw JdbcUtil.dataAccessException("Erreur d'archivage du patient " + id, e); }
    }

    private Patient one(String sql, long id) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) { ps.setLong(1, id); try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; } }
        catch (SQLException e) { throw JdbcUtil.dataAccessException("Erreur de lecture du patient " + id, e); }
    }
    private static String sortColumn(PatientSortField f) { return switch (f == null ? PatientSortField.NOM : f) { case NOM -> "nom"; case PRENOM -> "prenom"; case DATE_NAISSANCE -> "date_naissance"; case TELEPHONE -> "telephone"; case CREATED_AT -> "created_at"; case ID -> "id_patient"; }; }
    private static RuntimeException patientWriteException(String message, SQLException e) {
        if (e.getErrorCode() == 1062) return new RepositoryException("Le CIN ou le passeport est déjà associé à un autre patient", e);
        return JdbcUtil.dataAccessException(message, e);
    }
    private static void bind(PreparedStatement ps, Patient p) throws SQLException {
        ps.setString(1,p.nom()); ps.setString(2,p.prenom()); ps.setDate(3,Date.valueOf(p.dateNaissance())); ps.setString(4,p.sexe()==null?null:p.sexe().name().toUpperCase());
        ps.setString(5,p.cin()); ps.setString(6,p.passeport()); ps.setString(7,p.telephone()); ps.setString(8,p.email()); ps.setString(9,p.adresse()); ps.setString(10,p.profession()); ps.setString(11,p.groupeSanguin()); ps.setString(12,p.mutuelle()); ps.setString(13,p.numeroAssurance()); ps.setString(14,p.contactUrgenceNom()); ps.setString(15,p.contactUrgenceTelephone());
    }
    private static void bindAdministrativeUpdate(PreparedStatement ps, Patient p) throws SQLException {
        ps.setString(1,p.nom()); ps.setString(2,p.prenom()); ps.setDate(3,Date.valueOf(p.dateNaissance())); ps.setString(4,p.sexe()==null?null:p.sexe().name().toUpperCase());
        ps.setString(5,p.cin()); ps.setString(6,p.passeport()); ps.setString(7,p.telephone()); ps.setString(8,p.email()); ps.setString(9,p.adresse()); ps.setString(10,p.profession()); ps.setString(11,p.mutuelle()); ps.setString(12,p.numeroAssurance()); ps.setString(13,p.contactUrgenceNom()); ps.setString(14,p.contactUrgenceTelephone());
    }
    private static Patient map(ResultSet rs) throws SQLException {
        String sexe = rs.getString("sexe"); Timestamp created = rs.getTimestamp("created_at");
        return new Patient(rs.getLong("id_patient"), rs.getString("nom"), rs.getString("prenom"), rs.getDate("date_naissance").toLocalDate(), Sexe.fromString(sexe), rs.getString("cin"), rs.getString("passeport"), rs.getString("telephone"), rs.getString("email"), rs.getString("adresse"), rs.getString("profession"), rs.getString("groupe_sanguin"), rs.getString("mutuelle"), rs.getString("numero_assurance"), rs.getString("contact_urgence_nom"), rs.getString("contact_urgence_telephone"), rs.getBoolean("archive"), created == null ? null : created.toLocalDateTime());
    }
}
