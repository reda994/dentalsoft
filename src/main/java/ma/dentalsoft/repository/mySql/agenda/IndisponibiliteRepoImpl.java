package ma.dentalsoft.repository.mySql.agenda;

import ma.dentalsoft.domain.agenda.Indisponibilite;
import ma.dentalsoft.repository.api.agenda.IndisponibiliteRepo;
import ma.dentalsoft.shared.RepositoryException;
import java.sql.*;import java.time.LocalDateTime;import java.util.*;

public class IndisponibiliteRepoImpl implements IndisponibiliteRepo {
    private final Connection c;
    public IndisponibiliteRepoImpl(Connection c){this.c=Objects.requireNonNull(c);}
    private Indisponibilite map(ResultSet r)throws SQLException{return new Indisponibilite(r.getLong("id_indisponibilite"),r.getLong("id_medecin"),r.getTimestamp("debut").toLocalDateTime(),r.getTimestamp("fin").toLocalDateTime(),r.getString("motif"),r.getBoolean("actif"));}
    @Override public List<Indisponibilite> findByPeriod(long doctor,LocalDateTime start,LocalDateTime end){try(PreparedStatement s=c.prepareStatement("SELECT * FROM indisponibilites WHERE id_medecin=? AND actif=TRUE AND debut<? AND fin>? ORDER BY debut")){s.setLong(1,doctor);s.setTimestamp(2,Timestamp.valueOf(end));s.setTimestamp(3,Timestamp.valueOf(start));try(ResultSet r=s.executeQuery()){List<Indisponibilite> out=new ArrayList<>();while(r.next())out.add(map(r));return out;}}catch(SQLException e){throw new RepositoryException("Lecture indisponibilités impossible",e);}}
    @Override public boolean hasOverlap(long doctor,LocalDateTime start,LocalDateTime end){try(PreparedStatement s=c.prepareStatement("SELECT 1 FROM indisponibilites WHERE id_medecin=? AND actif=TRUE AND debut<? AND fin>? LIMIT 1")){s.setLong(1,doctor);s.setTimestamp(2,Timestamp.valueOf(end));s.setTimestamp(3,Timestamp.valueOf(start));try(ResultSet r=s.executeQuery()){return r.next();}}catch(SQLException e){throw new RepositoryException("Vérification indisponibilité impossible",e);}}
    @Override public Indisponibilite save(Indisponibilite a){try(PreparedStatement s=c.prepareStatement("INSERT INTO indisponibilites(id_medecin,debut,fin,motif) VALUES(?,?,?,?)",Statement.RETURN_GENERATED_KEYS)){s.setLong(1,a.medecinId());s.setTimestamp(2,Timestamp.valueOf(a.debut()));s.setTimestamp(3,Timestamp.valueOf(a.fin()));s.setString(4,a.motif());s.executeUpdate();try(ResultSet r=s.getGeneratedKeys()){if(r.next())return new Indisponibilite(r.getLong(1),a.medecinId(),a.debut(),a.fin(),a.motif(),true);}throw new SQLException("ID absent");}catch(SQLException e){throw new RepositoryException("Création indisponibilité impossible",e);}}
    @Override public boolean deactivate(long id,long doctor){try(PreparedStatement s=c.prepareStatement("UPDATE indisponibilites SET actif=FALSE WHERE id_indisponibilite=? AND id_medecin=? AND actif=TRUE")){s.setLong(1,id);s.setLong(2,doctor);return s.executeUpdate()>0;}catch(SQLException e){throw new RepositoryException("Annulation indisponibilité impossible",e);}}
}
