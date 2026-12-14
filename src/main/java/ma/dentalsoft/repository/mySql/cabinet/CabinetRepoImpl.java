package ma.dentalsoft.repository.mySql.cabinet;

import java.sql.Connection;
import java.sql.SQLException;
import ma.dentalsoft.domain.cabinet.CabinetMedical;
import ma.dentalsoft.repository.api.cabinet.CabinetRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;

public final class CabinetRepoImpl implements CabinetRepo {
    private final Connection connection;
    public CabinetRepoImpl(Connection connection) { this.connection=connection; }
    @Override public CabinetMedical find() {
        var sql="SELECT id_cabinet, nom, adresse, telephone, email, logo_path FROM cabinet_medical WHERE id_cabinet=1";
        try (var st=connection.prepareStatement(sql); var rs=st.executeQuery()) {
            if (!rs.next()) return null;
            return new CabinetMedical(rs.getInt("id_cabinet"),rs.getString("nom"),rs.getString("adresse"),rs.getString("telephone"),rs.getString("email"),rs.getString("logo_path"));
        } catch(SQLException e) { throw JdbcUtil.dataAccessException("Lecture des paramètres du cabinet impossible",e); }
    }
    @Override public boolean update(CabinetMedical c) {
        var sql="UPDATE cabinet_medical SET nom=?, adresse=?, telephone=?, email=?, logo_path=? WHERE id_cabinet=?";
        try(var st=connection.prepareStatement(sql)) { st.setString(1,c.nom()); st.setString(2,c.adresse()); st.setString(3,c.telephone()); st.setString(4,c.email()); st.setString(5,c.logoPath()); st.setInt(6,c.id()); return st.executeUpdate()==1; }
        catch(SQLException e) { throw JdbcUtil.dataAccessException("Modification des paramètres du cabinet impossible",e); }
    }
}
