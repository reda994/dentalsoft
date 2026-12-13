package ma.dentalsoft.repository.mySql.finance;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import ma.dentalsoft.domain.finance.Charge;
import ma.dentalsoft.repository.api.finance.ChargeRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
public final class ChargeRepoImpl implements ChargeRepo {
    private final Connection connection;
    public ChargeRepoImpl(Connection connection){this.connection=connection;}
    @Override public Charge save(Charge c){
        var sql="INSERT INTO charges(id_cabinet,id_auteur,titre,description,montant,date_charge) VALUES(1,?,?,?,?,COALESCE(?,CURRENT_TIMESTAMP))";
        try(var st=connection.prepareStatement(sql,java.sql.Statement.RETURN_GENERATED_KEYS)){
            st.setLong(1,c.authorId());st.setString(2,c.title());st.setString(3,c.description());st.setBigDecimal(4,c.amount());
            if(c.date()==null)st.setTimestamp(5,null);else st.setTimestamp(5,Timestamp.valueOf(c.date()));
            if(st.executeUpdate()!=1)throw new SQLException("Aucune charge enregistrée");
            try(var keys=st.getGeneratedKeys()){keys.next();return new Charge(keys.getLong(1),c.authorId(),c.title(),c.description(),c.amount(),c.date());}
        }catch(SQLException e){throw JdbcUtil.dataAccessException("Enregistrement de la charge impossible",e);}
    }
    @Override public List<Charge> findByPeriod(java.time.LocalDateTime from,java.time.LocalDateTime to){
        var out=new ArrayList<Charge>();var sql="SELECT id_charge,id_auteur,titre,description,montant,date_charge FROM charges WHERE date_charge>=? AND date_charge<? ORDER BY date_charge DESC,id_charge DESC";
        try(var st=connection.prepareStatement(sql)){st.setTimestamp(1,Timestamp.valueOf(from));st.setTimestamp(2,Timestamp.valueOf(to));try(var rs=st.executeQuery()){while(rs.next())out.add(new Charge(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getString(4),rs.getBigDecimal(5),rs.getTimestamp(6).toLocalDateTime()));}return out;}
        catch(SQLException e){throw JdbcUtil.dataAccessException("Lecture des charges impossible",e);}
    }
}
