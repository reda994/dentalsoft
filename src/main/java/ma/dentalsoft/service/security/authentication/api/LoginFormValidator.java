package ma.dentalsoft.service.security.authentication.api;

import java.util.Map;
import ma.dentalsoft.dto.security.authentication.AuthRequest;

public interface LoginFormValidator {
    Map<String, String> validate(AuthRequest request);
}
