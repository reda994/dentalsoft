package ma.dentalsoft.repository.mySql.indicateurs;

import ma.dentalsoft.repository.api.indicateurs.RdvIndicateursRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.shared.RepositoryException;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;

public class RdvIndicateursRepoImpl implements RdvIndicateursRepo {
    private final Connection connection;

    public RdvIndicateursRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public long countRdvDuJour(LocalDate date) {
        String sql = "SELECT COUNT(*) FROM rdv WHERE debut >= ? AND debut < ?";
        return countForDate(sql, date);
    }

    @Override
    public long countFileAttente(LocalDate date) {
        String sql = "SELECT COUNT(*) FROM rdv WHERE debut >= ? AND debut < ? AND statut IN (?, ?)";
        return countForDate(sql, date, "ARRIVE", "EN_COURS");
    }

    @Override
    public long countPatientsRecus(LocalDate dateDebut, LocalDate dateFin) {
        String sql = "SELECT COUNT(DISTINCT d.id_patient) FROM rdv r "
                + "JOIN dossiers_medicaux d ON d.id_dossier = r.id_dossier "
                + "WHERE r.statut = ? AND r.debut >= ? AND r.debut < ?";
        Timestamp start = Timestamp.valueOf(dateDebut.atStartOfDay());
        Timestamp endExclusive = Timestamp.valueOf(dateFin.plusDays(1).atStartOfDay());
        return count(sql, "TERMINE", start, endExclusive);
    }

    private long count(String sql, Object... parameters) {
        try (var statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
             var resultSet = statement.executeQuery()) {
            if (!resultSet.next()) throw new RepositoryException("La requête d'indicateur n'a retourné aucun résultat");
            return resultSet.getLong(1);
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant le calcul des indicateurs RDV", e);
        }
    }

    private long countForDate(String sql, LocalDate date, Object... extraParameters) {
        Timestamp start = Timestamp.valueOf(date.atStartOfDay());
        Timestamp endExclusive = Timestamp.valueOf(date.plusDays(1).atStartOfDay());
        Object[] parameters = new Object[extraParameters.length + 2];
        parameters[0] = start;
        parameters[1] = endExclusive;
        System.arraycopy(extraParameters, 0, parameters, 2, extraParameters.length);
        return count(sql, parameters);
    }
}
