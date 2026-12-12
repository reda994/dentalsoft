package ma.dentalsoft.repository.mySql.indicateurs;

import ma.dentalsoft.repository.api.indicateurs.ConsultationIndicateursRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.shared.RepositoryException;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;

public class ConsultationIndicateursRepoImpl implements ConsultationIndicateursRepo {
    private final Connection connection;

    public ConsultationIndicateursRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public long countConsultationsValidees(LocalDate dateDebut, LocalDate dateFin) {
        String sql = "SELECT COUNT(DISTINCT id_consultation) FROM consultations "
                + "WHERE statut = ? AND date_consultation >= ? AND date_consultation < ?";
        Timestamp start = Timestamp.valueOf(dateDebut.atStartOfDay());
        Timestamp endExclusive = Timestamp.valueOf(dateFin.plusDays(1).atStartOfDay());
        try (var statement = JdbcUtil.prepareStatement(connection, sql, false,
                "VALIDEE", start, endExclusive);
             var resultSet = statement.executeQuery()) {
            if (!resultSet.next()) throw new RepositoryException("La requête de consultations n'a retourné aucun résultat");
            return resultSet.getLong(1);
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant le calcul des consultations", e);
        }
    }
}
