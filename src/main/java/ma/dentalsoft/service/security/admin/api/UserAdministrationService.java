package ma.dentalsoft.service.security.admin.api;

import java.util.List;
import ma.dentalsoft.dto.security.admin.UserAccountDto;
import ma.dentalsoft.dto.security.admin.UserAccountRequest;

public interface UserAdministrationService {
    List<UserAccountDto> listAccounts();
    UserAccountDto create(UserAccountRequest request);
    UserAccountDto update(UserAccountRequest request);
    void setActive(long userId, boolean active);
}
