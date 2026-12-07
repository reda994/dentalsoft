package ma.dentalsoft.service.shared;

public class ServiceException extends ma.dentalsoft.service.shared.exception.ServiceException {
    public ServiceException(String message) {
        super(message);
    }
    public ServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
