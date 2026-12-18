package ma.dentalsoft.service.shared.transaction;

import ma.dentalsoft.service.shared.exception.ServiceException;

import java.sql.Connection;
import java.sql.SQLException;

public class JdbcTransactionManager {
    private final Connection connection;

    public JdbcTransactionManager(Connection connection) {
        if (connection == null) throw new ServiceException("La connexion JDBC est obligatoire");
        this.connection = connection;
    }

    public <T> T execute(TransactionCallback<T> callback) {
        if (callback == null) throw new ServiceException("Le callback transactionnel est obligatoire");
        boolean isLocalTx = false;
        try {
            if (connection.getAutoCommit()) {
                connection.setAutoCommit(false);
                isLocalTx = true;
            }
            T result = callback.execute();
            if (isLocalTx) connection.commit();
            return result;
        } catch (Exception ex) {
            rollback(isLocalTx, ex);
            if (ex instanceof ServiceException se) throw se;
            if (ex instanceof IllegalArgumentException validationError) throw validationError;
            throw new ServiceException("Échec de la transaction : " + ex.getMessage(), ex);
        } finally {
            restoreAutoCommit(isLocalTx);
        }
    }

    private void rollback(boolean isLocalTx, Exception original) {
        if (!isLocalTx) return;
        try {
            connection.rollback();
        } catch (SQLException sqle) {
            original.addSuppressed(sqle);
        }
    }

    private void restoreAutoCommit(boolean isLocalTx) {
        if (!isLocalTx) return;
        try {
            connection.setAutoCommit(true);
        } catch (SQLException exception) { /* La transaction a déjà été commitée ou annulée. */ }
    }
}
