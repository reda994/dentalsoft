package ma.dentalsoft.repository.mySql.finance;
import java.math.BigDecimal;import java.sql.Connection;import java.sql.SQLException;import java.sql.Timestamp;import java.time.LocalDateTime;
import ma.dentalsoft.repository.api.finance.FinancialReportRepo;import ma.dentalsoft.repository.jdbc.JdbcUtil;
public final class FinancialReportRepoImpl implements FinancialReportRepo {
    private final Connection connection;public FinancialReportRepoImpl(Connection c){connection=c;}
    @Override public BigDecimal payments(LocalDateTime f,LocalDateTime t){return sum("SELECT COALESCE(SUM(montant),0) FROM paiements WHERE date_paiement>=? AND date_paiement<?",f,t);}
    @Override public BigDecimal expenses(LocalDateTime f,LocalDateTime t){return sum("SELECT COALESCE(SUM(montant),0) FROM charges WHERE date_charge>=? AND date_charge<?",f,t);}
    private BigDecimal sum(String sql,LocalDateTime f,LocalDateTime t){try(var st=connection.prepareStatement(sql)){st.setTimestamp(1,Timestamp.valueOf(f));st.setTimestamp(2,Timestamp.valueOf(t));try(var rs=st.executeQuery()){rs.next();return rs.getBigDecimal(1);}}catch(SQLException e){throw JdbcUtil.dataAccessException("Calcul des indicateurs financiers impossible",e);}}
}
