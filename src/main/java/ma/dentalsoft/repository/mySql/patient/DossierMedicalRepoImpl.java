package ma.dentalsoft.repository.mySql.patient;

import ma.dentalsoft.domain.patient.DossierMedical;
import ma.dentalsoft.repository.api.patient.DossierMedicalRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.shared.RepositoryException;
import java.sql.*;
import java.util.UUID;

public final class DossierMedicalRepoImpl implements DossierMedicalRepo {
    private final Connection connection;
    public DossierMedicalRepoImpl(Connection connection) { this.connection = connection; }
    @Override public DossierMedical findByPatientId(long patientId) {
        try (PreparedStatement ps = connection.prepareStatement("SELECT id_dossier, numero_dossier, id_patient, id_medecin_createur, date_creation, date_derniere_mise_a_jour FROM dossiers_medicaux WHERE id_patient=?")) {
            ps.setLong(1, patientId); try (ResultSet rs = ps.executeQuery()) { if (!rs.next()) return null; long doctor=rs.getLong("id_medecin_createur"); Long doctorId=rs.wasNull()?null:doctor; return new DossierMedical(rs.getLong("id_dossier"), rs.getString("numero_dossier"), rs.getLong("id_patient"), doctorId, rs.getTimestamp("date_creation").toLocalDateTime(), rs.getTimestamp("date_derniere_mise_a_jour").toLocalDateTime()); }
        } catch (SQLException e) { throw JdbcUtil.dataAccessException("Erreur de lecture du dossier médical", e); }
    }
    @Override public DossierMedical insert(long patientId, Long doctorId) {
        String number="DM-"+UUID.randomUUID().toString().replace("-", "").substring(0, 20).toUpperCase();
        try (PreparedStatement ps=connection.prepareStatement("INSERT INTO dossiers_medicaux(numero_dossier,id_patient,id_medecin_createur) VALUES(?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1,number); ps.setLong(2,patientId); if(doctorId==null) ps.setNull(3,Types.BIGINT); else ps.setLong(3,doctorId);
            if(ps.executeUpdate()!=1) throw new RepositoryException("Le dossier médical n'a pas été créé");
            try(ResultSet keys=ps.getGeneratedKeys()){ if(!keys.next()) throw new RepositoryException("Identifiant dossier non retourné"); return findByPatientId(patientId); }
        } catch(SQLException e){ throw JdbcUtil.dataAccessException("Erreur pendant la création du dossier médical",e); }
    }
}
