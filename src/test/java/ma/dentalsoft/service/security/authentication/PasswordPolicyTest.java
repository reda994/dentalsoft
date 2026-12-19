package ma.dentalsoft.service.security.authentication;

import ma.dentalsoft.service.security.authentication.api.PasswordPolicy;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class PasswordPolicyTest {
    @Test
    void acceptsPasswordMeetingEveryRequirement() {
        assertNull(PasswordPolicy.validationError("Dental@27"));
    }

    @Test
    void rejectsPasswordShorterThanEightCharacters() {
        assertNotNull(PasswordPolicy.validationError("Ab1@xyz"));
    }

    @Test
    void rejectsPasswordWithoutUppercase() {
        assertNotNull(PasswordPolicy.validationError("dental@27"));
    }

    @Test
    void rejectsPasswordWithoutLowercase() {
        assertNotNull(PasswordPolicy.validationError("DENTAL@27"));
    }

    @Test
    void rejectsPasswordWithoutDigit() {
        assertNotNull(PasswordPolicy.validationError("Dental@xx"));
    }

    @Test
    void rejectsPasswordWithoutSpecialCharacter() {
        assertNotNull(PasswordPolicy.validationError("Dentalsoft27"));
    }

    @Test
    void rejectsPasswordContainingControlCharacters() {
        assertNotNull(PasswordPolicy.validationError("Dental\n@27"));
    }

    @Test
    void acceptsPasswordAtMaximumLength() {
        assertNull(PasswordPolicy.validationError("A1@" + "a".repeat(125)));
    }

    @Test
    void rejectsPasswordLongerThanMaximumLength() {
        assertNotNull(PasswordPolicy.validationError("A1@" + "a".repeat(126)));
    }
}