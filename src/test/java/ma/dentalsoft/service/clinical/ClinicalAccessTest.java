package ma.dentalsoft.service.clinical;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.service.shared.ServiceException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClinicalAccessTest {
    @AfterEach
    void clearSession() {
        SessionManager.clear();
    }

    @Test
    void permitsDoctorWithClinicalPrivilege() {
        SessionManager.setSession(principal(RoleType.MEDECIN, List.of("CLINICAL_WRITE")));

        assertDoesNotThrow(() -> ClinicalAccess.require("CLINICAL_WRITE"));
    }

    @Test
    void rejectsSecretaryEvenIfClinicalPrivilegeIsPresent() {
        SessionManager.setSession(principal(RoleType.SECRETAIRE, List.of("CLINICAL_WRITE")));

        assertThrows(ServiceException.class, () -> ClinicalAccess.require("CLINICAL_WRITE"));
    }

    private static UserPrincipal principal(RoleType role, List<String> privileges) {
        return new UserPrincipal(7L, "Médecin Test", "test@example.ma", "medecin.test",
                role, null, privileges, null, null, List.of(role));
    }
}
