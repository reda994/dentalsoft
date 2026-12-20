package ma.dentalsoft.repository.mySql.patient;

import ma.dentalsoft.domain.patient.DossierMedical;
import ma.dentalsoft.domain.patient.PatientMedicalHistoryItem;
import ma.dentalsoft.repository.api.patient.DossierMedicalRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.shared.RepositoryException;

import java.sql.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.ArrayList;
import java.util.List;

public final class DossierMedicalRepoImpl implements DossierMedicalRepo {
    private final Connection connection;

    public DossierMedicalRepoImpl(Connection connection) { this.connection = connection; }

    @Override public DossierMedical findByPatientId(long patientId) {
        String sql = "SELECT id_dossier, numero_dossier, id_patient, id_medecin_createur, date_creation, date_derniere_mise_a_jour " +
                "FROM dossiers_medicaux WHERE id_patient=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                long doctor = rs.getLong("id_medecin_createur");
                Long doctorId = rs.wasNull() ? null : doctor;
                return new DossierMedical(rs.getLong("id_dossier"), rs.getString("numero_dossier"), rs.getLong("id_patient"),
                        doctorId, rs.getTimestamp("date_creation").toLocalDateTime(), rs.getTimestamp("date_derniere_mise_a_jour").toLocalDateTime());
            }
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur de lecture du dossier medical", e);
        }
    }

    @Override public DossierMedical insert(long patientId, Long doctorId) {
        String sql = "INSERT INTO dossiers_medicaux(numero_dossier,id_patient,id_medecin_createur) VALUES(?,?,?)";
        for (int attempt = 0; attempt < 5; attempt++) {
            try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, generateNumber());
                ps.setLong(2, patientId);
                if (doctorId == null) ps.setNull(3, Types.BIGINT); else ps.setLong(3, doctorId);
                if (ps.executeUpdate() != 1) throw new RepositoryException("Le dossier medical n'a pas ete cree");
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new RepositoryException("Identifiant dossier non retourne");
                    return findByPatientId(patientId);
                }
            } catch (SQLException e) {
                if (e.getErrorCode() == 1062 && attempt < 4) continue;
                throw JdbcUtil.dataAccessException("Erreur pendant la creation du dossier medical", e);
            }
        }
        throw new RepositoryException("Impossible de generer un numero de dossier unique");
    }

    @Override public List<PatientMedicalHistoryItem> findHistoryByDossierId(long dossierId) {
        String sql = "SELECT date_event,type,titre,details,statut FROM (" +
                "SELECT debut AS date_event,'RDV' AS type,CONCAT('Rendez-vous #',id_rdv) AS titre,motif AS details,statut,id_rdv AS event_id FROM rdv WHERE id_dossier=? " +
                "UNION ALL SELECT c.date_consultation,'CONSULTATION',CONCAT('Consultation #',c.id_consultation)," +
                "CONCAT(COALESCE(c.observation,''),IF(COUNT(i.id_intervention)>0,CONCAT('\\nActes : ',GROUP_CONCAT(CONCAT(i.libelle_acte_snapshot,' x',i.quantite) ORDER BY i.id_intervention SEPARATOR ', ')),'')),c.statut,c.id_consultation " +
                "FROM consultations c LEFT JOIN interventions i ON i.id_consultation=c.id_consultation WHERE c.id_dossier=? GROUP BY c.id_consultation " +
                "UNION ALL SELECT o.date_creation,'ORDONNANCE',CONCAT('Ordonnance #',o.id_ordonnance)," +
                "COALESCE(GROUP_CONCAT(CONCAT(p.nom_medicament_snapshot,' x',p.quantite,' — ',p.frequence,' — ',p.duree_jours,' j') ORDER BY p.id_prescription SEPARATOR ', '),''),o.statut,o.id_ordonnance " +
                "FROM ordonnances o LEFT JOIN prescriptions p ON p.id_ordonnance=o.id_ordonnance JOIN consultations c ON c.id_consultation=o.id_consultation WHERE c.id_dossier=? GROUP BY o.id_ordonnance " +
                "UNION ALL SELECT CAST(cert.date_creation AS DATETIME),'CERTIFICAT',CONCAT('Certificat #',cert.id_certificat)," +
                "CONCAT(COALESCE(cert.motif,''),' (',cert.date_debut,' - ',cert.date_fin,')'),cert.statut,cert.id_certificat " +
                "FROM certificats cert JOIN consultations c ON c.id_consultation=cert.id_consultation WHERE c.id_dossier=? " +
                "UNION ALL SELECT da.date_association,'ANTECEDENT',a.libelle,CONCAT('Risque : ',da.niveau_risque,IF(da.commentaire IS NULL OR da.commentaire='','',' — '),COALESCE(da.commentaire,'')),IF(da.actif,'ACTIF','INACTIF'),da.id_antecedent " +
                "FROM dossier_antecedents da JOIN antecedents a ON a.id_antecedent=da.id_antecedent WHERE da.id_dossier=?" +
                ") history ORDER BY date_event DESC,event_id DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) ps.setLong(i, dossierId);
            try (ResultSet rs = ps.executeQuery()) {
                List<PatientMedicalHistoryItem> history = new ArrayList<>();
                while (rs.next()) history.add(new PatientMedicalHistoryItem(rs.getTimestamp("date_event").toLocalDateTime(),
                        rs.getString("type"), rs.getString("titre"), rs.getString("details"), rs.getString("statut")));
                return history;
            }
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur de lecture de l'historique medical", e);
        }
    }

    static String generateNumber() {
        return "DM-" + ThreadLocalRandom.current().nextInt(10_000_000, 100_000_000);
    }
}
