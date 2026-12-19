package ma.dentalsoft.repository.mySql.patient;

import ma.dentalsoft.domain.patient.*;
import ma.dentalsoft.repository.api.patient.AntecedentRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class AntecedentRepoImpl implements AntecedentRepo {
    private final Connection connection;
    public AntecedentRepoImpl(Connection connection){this.connection=connection;}
    @Override public List<Antecedent> findActiveCatalog(){
        String sql="SELECT id_antecedent,code,type,libelle,description,priorite,actif FROM antecedents WHERE actif=TRUE ORDER BY type,libelle";
        try(PreparedStatement ps=connection.prepareStatement(sql);ResultSet rs=ps.executeQuery()){List<Antecedent> out=new ArrayList<>();while(rs.next())out.add(new Antecedent(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),rs.getBoolean(7)));return out;}
        catch(SQLException e){throw JdbcUtil.dataAccessException("Erreur de lecture des antécédents",e);}
    }
    @Override public List<Antecedent> findCatalogIncludingInactive(){
        String sql="SELECT id_antecedent,code,type,libelle,description,priorite,actif FROM antecedents ORDER BY type,libelle";
        try(PreparedStatement ps=connection.prepareStatement(sql);ResultSet rs=ps.executeQuery()){List<Antecedent> out=new ArrayList<>();while(rs.next())out.add(new Antecedent(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),rs.getBoolean(7)));return out;}
        catch(SQLException e){throw JdbcUtil.dataAccessException("Erreur de lecture du référentiel des antécédents",e);}
    }
    @Override public boolean isActiveCatalogItem(long antecedentId){
        try(PreparedStatement ps=connection.prepareStatement("SELECT 1 FROM antecedents WHERE id_antecedent=? AND actif=TRUE FOR UPDATE")){ps.setLong(1,antecedentId);try(ResultSet rs=ps.executeQuery()){return rs.next();}}
        catch(SQLException e){throw JdbcUtil.dataAccessException("Erreur de vérification de l'antécédent",e);}
    }
    @Override public List<DossierAntecedent> findForDossier(long dossierId,boolean includeInactive){
        String sql="SELECT id_dossier,id_antecedent,niveau_risque,commentaire,actif,date_association FROM dossier_antecedents WHERE id_dossier=? AND (?=TRUE OR actif=TRUE) ORDER BY date_association DESC";
        try(PreparedStatement ps=connection.prepareStatement(sql)){ps.setLong(1,dossierId);ps.setBoolean(2,includeInactive);try(ResultSet rs=ps.executeQuery()){List<DossierAntecedent> out=new ArrayList<>();while(rs.next())out.add(new DossierAntecedent(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getString(4),rs.getBoolean(5),rs.getTimestamp(6).toLocalDateTime()));return out;}}
        catch(SQLException e){throw JdbcUtil.dataAccessException("Erreur de lecture des antécédents du dossier",e);}
    }
    @Override public void associate(DossierAntecedent a){
        String sql="INSERT INTO dossier_antecedents(id_dossier,id_antecedent,niveau_risque,commentaire,actif) VALUES(?,?,?,?,TRUE) ON DUPLICATE KEY UPDATE niveau_risque=VALUES(niveau_risque),commentaire=VALUES(commentaire),actif=TRUE,date_association=CURRENT_TIMESTAMP";
        try(PreparedStatement ps=connection.prepareStatement(sql)){ps.setLong(1,a.dossierId());ps.setLong(2,a.antecedentId());ps.setString(3,a.niveauRisque());ps.setString(4,a.commentaire());ps.executeUpdate();}
        catch(SQLException e){throw JdbcUtil.dataAccessException("Erreur d'association de l'antécédent au dossier",e);}
    }
    @Override public boolean setAssociationActive(long dossier,long antecedent,boolean active){return update("UPDATE dossier_antecedents SET actif=? WHERE id_dossier=? AND id_antecedent=? AND actif<>?",active,dossier,antecedent,active);}
    @Override public boolean setCatalogActive(long id,boolean active){return update("UPDATE antecedents SET actif=? WHERE id_antecedent=? AND actif<>?",active,id,active);}
    private boolean update(String sql,boolean active,long id1,long id2,boolean state){try(PreparedStatement ps=connection.prepareStatement(sql)){ps.setBoolean(1,active);ps.setLong(2,id1);ps.setLong(3,id2);ps.setBoolean(4,state);return ps.executeUpdate()>0;}catch(SQLException e){throw JdbcUtil.dataAccessException("Erreur de désactivation d'antécédent",e);}}
    private boolean update(String sql,boolean active,long id,boolean state){try(PreparedStatement ps=connection.prepareStatement(sql)){ps.setBoolean(1,active);ps.setLong(2,id);ps.setBoolean(3,state);return ps.executeUpdate()>0;}catch(SQLException e){throw JdbcUtil.dataAccessException("Erreur de désactivation du référentiel",e);}}
}
