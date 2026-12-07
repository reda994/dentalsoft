package ma.dentalsoft.service.shared.transaction;

@FunctionalInterface
public interface TransactionCallback<T> {
    T execute() throws Exception;
}
