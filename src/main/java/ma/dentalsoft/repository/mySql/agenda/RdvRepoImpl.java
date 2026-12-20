package ma.dentalsoft.repository.mySql.agenda;

import ma.dentalsoft.domain.agenda.Rdv;
import ma.dentalsoft.domain.enums.StatutRdv;
import ma.dentalsoft.repository.api.agenda.RdvRepo;
import ma.dentalsoft.dto.agenda.response.AgendaEntryDto;
import ma.dentalsoft.dto.agenda.response.DoctorAgendaOptionDto;
import ma.dentalsoft.shared.RepositoryException;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class RdvRepoImpl implements RdvRepo {
    private final Connection c;
    public RdvRepoImpl(Connection c) { this.c = Objects.requireNonNull(c); }
    private Rdv map(ResultSet r) throws SQLException {
        Timestamp arrived = r.getTimestamp("arrivee_at");
        return new Rdv(r.getLong("id_rdv"), r.getLong("id_dossier"), r.getLong("id_medecin"),
                r.getTimestamp("debut").toLocalDateTime(), r.getTimestamp("fin").toLocalDateTime(),
                r.getString("motif"), StatutRdv.valueOf(r.getString("statut")), arrived == null ? null : arrived.toLocalDateTime());
    }
    private static final String COLS="id_rdv,id_dossier,id_medecin,debut,fin,motif,statut,arrivee_at";
    @Override public Optional<Rdv> findById(long id) { return queryOne("SELECT "+COLS+" FROM rdv WHERE id_rdv=?", id); }
    @Override public Optional<Rdv> findByIdForUpdate(long id) { return queryOne("SELECT "+COLS+" FROM rdv WHERE id_rdv=? FOR UPDATE", id); }
    @Override public List<Rdv> findByPeriod(long medecinId, LocalDateTime debut, LocalDateTime fin) {
        return query("SELECT "+COLS+" FROM rdv WHERE id_medecin=? AND debut<? AND fin>? ORDER BY debut", medecinId, fin, debut);
    }
    @Override public List<Rdv> findQueue(long medecinId, LocalDateTime debut, LocalDateTime fin) {
        return query("SELECT "+COLS+" FROM rdv WHERE id_medecin=? AND debut>=? AND debut<? AND statut='ARRIVE' ORDER BY arrivee_at,debut,id_rdv", medecinId, debut, fin);
    }
    @Override public List<AgendaEntryDto> findAgendaEntries(LocalDateTime debut,LocalDateTime fin,Long doctor,StatutRdv status){
        return searchAgendaEntries(debut,fin,doctor,status,null);
    }
    @Override public List<AgendaEntryDto> searchAgendaEntries(LocalDateTime debut,LocalDateTime fin,Long doctor,StatutRdv status,String patientQuery){
        String sql="SELECT r.id_rdv,r.id_dossier,p.id_patient,p.nom AS patient_nom,p.prenom AS patient_prenom,r.id_medecin,u.nom AS medecin_nom,u.prenom AS medecin_prenom,r.debut,r.fin,r.motif,r.statut,r.arrivee_at FROM rdv r JOIN dossiers_medicaux d ON d.id_dossier=r.id_dossier JOIN patients p ON p.id_patient=d.id_patient JOIN utilisateurs u ON u.id_utilisateur=r.id_medecin WHERE r.debut>=? AND r.debut<?"+(doctor==null?"":" AND r.id_medecin=?")+(status==null?"":" AND r.statut=?")+" ORDER BY r.debut,r.id_rdv";
        String query=patientQuery==null?"":patientQuery.trim();
        if(!query.isEmpty())sql=sql.replace(" ORDER BY", " AND (LOWER(CONCAT_WS(' ',p.prenom,p.nom)) LIKE LOWER(?) OR CAST(p.id_patient AS CHAR) LIKE ?) ORDER BY");
        List<Object> values=new ArrayList<>(List.of(debut,fin));if(doctor!=null)values.add(doctor);if(status!=null)values.add(status.name());
        if(!query.isEmpty()){String pattern="%"+query+"%";values.add(pattern);values.add(pattern);}
        return queryEntries(sql,values.toArray());
    }
    @Override public List<AgendaEntryDto> findAffectedAgendaEntries(long doctor,LocalDateTime start,LocalDateTime end){
        String sql="SELECT r.id_rdv,r.id_dossier,p.id_patient,p.nom AS patient_nom,p.prenom AS patient_prenom,r.id_medecin,u.nom AS medecin_nom,u.prenom AS medecin_prenom,r.debut,r.fin,r.motif,r.statut,r.arrivee_at FROM rdv r JOIN dossiers_medicaux d ON d.id_dossier=r.id_dossier JOIN patients p ON p.id_patient=d.id_patient JOIN utilisateurs u ON u.id_utilisateur=r.id_medecin WHERE r.id_medecin=? AND r.debut<? AND r.fin>? AND r.statut NOT IN ('ANNULE','ABSENT','TERMINE') ORDER BY r.debut,r.id_rdv";
        return queryEntries(sql,doctor,end,start);
    }
    @Override public Optional<AgendaEntryDto> findAgendaEntryById(long id){
        List<AgendaEntryDto> entries=queryEntries("SELECT r.id_rdv,r.id_dossier,p.id_patient,p.nom AS patient_nom,p.prenom AS patient_prenom,r.id_medecin,u.nom AS medecin_nom,u.prenom AS medecin_prenom,r.debut,r.fin,r.motif,r.statut,r.arrivee_at FROM rdv r JOIN dossiers_medicaux d ON d.id_dossier=r.id_dossier JOIN patients p ON p.id_patient=d.id_patient JOIN utilisateurs u ON u.id_utilisateur=r.id_medecin WHERE r.id_rdv=?",id);
        return entries.stream().findFirst();
    }
    @Override public List<DoctorAgendaOptionDto> findActiveDoctors(){
        String sql="SELECT DISTINCT u.id_utilisateur,u.nom,u.prenom FROM utilisateurs u JOIN medecins m ON m.id_utilisateur=u.id_utilisateur JOIN utilisateur_roles ur ON ur.id_utilisateur=u.id_utilisateur JOIN roles r ON r.id_role=ur.id_role WHERE r.type='MEDECIN' AND u.actif=TRUE ORDER BY u.nom,u.prenom";
        try(PreparedStatement statement=c.prepareStatement(sql);ResultSet result=statement.executeQuery()){
            List<DoctorAgendaOptionDto> doctors=new ArrayList<>();
            while(result.next())doctors.add(new DoctorAgendaOptionDto(result.getLong("id_utilisateur"),result.getString("nom"),result.getString("prenom")));
            return doctors;
        }catch(SQLException e){throw new RepositoryException("Lecture des médecins actifs impossible",e);}
    }
    @Override public Optional<Long> findActiveDossierIdByPatient(long patientId){
        try(PreparedStatement statement=c.prepareStatement("SELECT d.id_dossier FROM dossiers_medicaux d JOIN patients p ON p.id_patient=d.id_patient WHERE p.id_patient=? AND p.archive=FALSE")){
            statement.setLong(1,patientId);
            try(ResultSet result=statement.executeQuery()){return result.next()?Optional.of(result.getLong("id_dossier")):Optional.empty();}
        }catch(SQLException e){throw new RepositoryException("Lecture du dossier du patient impossible",e);}
    }
    @Override public List<AgendaEntryDto> findQueueEntries(LocalDateTime debut,LocalDateTime fin,Long doctor){
        String sql="SELECT r.id_rdv,r.id_dossier,p.id_patient,p.nom AS patient_nom,p.prenom AS patient_prenom,r.id_medecin,u.nom AS medecin_nom,u.prenom AS medecin_prenom,r.debut,r.fin,r.motif,r.statut,r.arrivee_at FROM rdv r JOIN dossiers_medicaux d ON d.id_dossier=r.id_dossier JOIN patients p ON p.id_patient=d.id_patient JOIN utilisateurs u ON u.id_utilisateur=r.id_medecin WHERE r.debut>=? AND r.debut<? AND r.statut='ARRIVE'"+(doctor==null?"":" AND r.id_medecin=?")+" ORDER BY r.arrivee_at,r.debut,r.id_rdv";
        List<Object> values=new ArrayList<>(List.of(debut,fin));if(doctor!=null)values.add(doctor);
        return queryEntries(sql,values.toArray());
    }
    @Override public boolean hasOverlap(long doctor, LocalDateTime start, LocalDateTime end, Long excluded) {
        String sql="SELECT 1 FROM rdv WHERE id_medecin=? AND debut<? AND fin>? AND statut NOT IN ('ANNULE','ABSENT','TERMINE')"+(excluded==null?"":" AND id_rdv<>?")+" LIMIT 1";
        List<Object> p=new ArrayList<>(List.of(doctor,end,start)); if(excluded!=null)p.add(excluded); return exists(sql,p.toArray());
    }
    @Override public boolean dossierHasOverlap(long dossierId, LocalDateTime start, LocalDateTime end, Long excluded) {
        try(PreparedStatement s=c.prepareStatement("SELECT id_dossier FROM dossiers_medicaux WHERE id_dossier=? FOR UPDATE")){
            s.setLong(1,dossierId);
            try(ResultSet r=s.executeQuery()){if(!r.next())return false;}
        }catch(SQLException e){throw new RepositoryException("Verrouillage du dossier médical impossible",e);}
        String sql="SELECT 1 FROM rdv WHERE id_dossier=? AND debut<? AND fin>? AND statut NOT IN ('ANNULE','ABSENT','TERMINE')"+(excluded==null?"":" AND id_rdv<>?")+" LIMIT 1";
        List<Object> p=new ArrayList<>(List.of(dossierId,end,start)); if(excluded!=null)p.add(excluded); return exists(sql,p.toArray());
    }
    @Override public boolean overlapsUnavailability(long doctor, LocalDateTime start, LocalDateTime end) {
        return exists("SELECT 1 FROM indisponibilites WHERE id_medecin=? AND actif=TRUE AND debut<? AND fin>? LIMIT 1",doctor,end,start);
    }
    @Override public boolean dossierExistsAndPatientActive(long id) { return exists("SELECT 1 FROM dossiers_medicaux d JOIN patients p ON p.id_patient=d.id_patient WHERE d.id_dossier=? AND p.archive=FALSE",id); }
    @Override public boolean doctorActive(long id) { return exists("SELECT 1 FROM medecins m JOIN utilisateurs u ON u.id_utilisateur=m.id_utilisateur JOIN utilisateur_roles ur ON ur.id_utilisateur=u.id_utilisateur JOIN roles r ON r.id_role=ur.id_role WHERE m.id_utilisateur=? AND u.actif=TRUE AND r.type='MEDECIN'",id); }
    @Override public Rdv save(Rdv a) {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO rdv(id_dossier,id_medecin,debut,fin,motif,statut) VALUES(?,?,?,?,?,'PLANIFIE')",Statement.RETURN_GENERATED_KEYS)) {
            s.setLong(1,a.dossierId());s.setLong(2,a.medecinId());s.setTimestamp(3,Timestamp.valueOf(a.debut()));s.setTimestamp(4,Timestamp.valueOf(a.fin()));s.setString(5,a.motif());s.executeUpdate();
            try(ResultSet k=s.getGeneratedKeys()){if(k.next())return findById(k.getLong(1)).orElseThrow();} throw new SQLException("Identifiant du rendez-vous absent");
        } catch(SQLException e){throw new RepositoryException("Création du rendez-vous impossible",e);}
    }
    @Override public boolean update(Rdv a) { return execute("UPDATE rdv SET id_dossier=?,id_medecin=?,debut=?,fin=?,motif=? WHERE id_rdv=?",a.dossierId(),a.medecinId(),a.debut(),a.fin(),a.motif(),a.id())>0; }
    @Override public boolean updateStatus(long id, StatutRdv st, LocalDateTime at) { return execute("UPDATE rdv SET statut=?,arrivee_at=? WHERE id_rdv=?",st,at,id)>0; }
    @Override public void lockDoctor(long id) { try(PreparedStatement s=c.prepareStatement("SELECT id_utilisateur FROM medecins WHERE id_utilisateur=? FOR UPDATE")){s.setLong(1,id);try(ResultSet r=s.executeQuery()){if(!r.next())throw new RepositoryException("Médecin introuvable");}}catch(SQLException e){throw new RepositoryException("Verrouillage du médecin impossible",e);} }
    private Optional<Rdv> queryOne(String sql,Object...p){List<Rdv> l=query(sql,p);return l.stream().findFirst();}
    private List<AgendaEntryDto> queryEntries(String sql,Object...p){try(PreparedStatement s=c.prepareStatement(sql)){bind(s,p);try(ResultSet r=s.executeQuery()){List<AgendaEntryDto> out=new ArrayList<>();while(r.next()){Timestamp arrival=r.getTimestamp("arrivee_at");out.add(new AgendaEntryDto(r.getLong("id_rdv"),r.getLong("id_dossier"),r.getLong("id_patient"),r.getString("patient_nom"),r.getString("patient_prenom"),r.getLong("id_medecin"),r.getString("medecin_nom"),r.getString("medecin_prenom"),r.getTimestamp("debut").toLocalDateTime(),r.getTimestamp("fin").toLocalDateTime(),r.getString("motif"),StatutRdv.valueOf(r.getString("statut")),arrival==null?null:arrival.toLocalDateTime()));}return out;}}catch(SQLException e){throw new RepositoryException("Lecture de l'agenda impossible",e);}}
    private List<Rdv> query(String sql,Object...p){try(PreparedStatement s=c.prepareStatement(sql)){bind(s,p);try(ResultSet r=s.executeQuery()){List<Rdv> out=new ArrayList<>();while(r.next())out.add(map(r));return out;}}catch(SQLException e){throw new RepositoryException("Lecture des rendez-vous impossible",e);}}
    private boolean exists(String sql,Object...p){try(PreparedStatement s=c.prepareStatement(sql)){bind(s,p);try(ResultSet r=s.executeQuery()){return r.next();}}catch(SQLException e){throw new RepositoryException("Vérification agenda impossible",e);}}
    private int execute(String sql,Object...p){try(PreparedStatement s=c.prepareStatement(sql)){bind(s,p);return s.executeUpdate();}catch(SQLException e){throw new RepositoryException("Mise à jour agenda impossible",e);}}
    private void bind(PreparedStatement s,Object...p)throws SQLException{
        for(int i=0;i<p.length;i++){
            Object value=p[i];
            if(value instanceof LocalDateTime dateTime)s.setTimestamp(i+1,Timestamp.valueOf(dateTime));
            else if(value instanceof Enum<?> enumValue)s.setString(i+1,enumValue.name());
            else s.setObject(i+1,value);
        }
    }
}
