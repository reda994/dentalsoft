package ma.dentalsoft.service.security.authorization;

import java.util.List;
import java.util.Set;
import ma.dentalsoft.domain.enums.RoleType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RolePrivilegePolicyTest {
    @Test
    void adminCombinationKeepsAdministrativeAccessButBlocksClinicalAndFinancialAccess() {
        var privileges = RolePrivilegePolicy.effectivePrivileges(
                List.of(RoleType.ADMIN, RoleType.MEDECIN),
                List.of("AUTH_SESSION_MANAGE", "USER_MANAGE", "CABINET_MANAGE", "PATIENT_READ",
                        "CLINICAL_READ", "BILLING_READ", "EXPENSE_MANAGE", "FINANCIAL_REPORT_READ"));

        assertEquals(Set.of("AUTH_SESSION_MANAGE", "USER_MANAGE", "CABINET_MANAGE"), Set.copyOf(privileges));
        assertFalse(privileges.contains("CLINICAL_READ"));
        assertFalse(privileges.contains("BILLING_READ"));
        assertFalse(privileges.contains("FINANCIAL_REPORT_READ"));
    }

    @Test
    void nonAdminRoleCombinationRetainsTheUnionOfItsPrivileges() {
        var privileges = RolePrivilegePolicy.effectivePrivileges(
                List.of(RoleType.MEDECIN, RoleType.SECRETAIRE),
                List.of("PATIENT_READ", "CLINICAL_READ", "BILLING_READ"));

        assertTrue(privileges.containsAll(List.of("PATIENT_READ", "CLINICAL_READ", "BILLING_READ")));
    }
}