package ma.dentalsoft.service.security.authentication.api;

public final class PasswordPolicy {
    private static final int PASSWORD_MAX = 128;

    private PasswordPolicy() {}

    public static String validationError(String password) {
        if (password == null || password.length() < 8) {
            return "Le mot de passe doit contenir au moins 8 caractères";
        }
        if (password.length() > PASSWORD_MAX) {
            return "Le mot de passe ne doit pas dépasser 128 caractères";
        }
        if (password.chars().anyMatch(Character::isISOControl)) {
            return "Le mot de passe contient des caractères invalides";
        }
        if (password.chars().noneMatch(Character::isUpperCase)) {
            return "Le mot de passe doit contenir au moins une majuscule";
        }
        if (password.chars().noneMatch(Character::isLowerCase)) {
            return "Le mot de passe doit contenir au moins une minuscule";
        }
        if (password.chars().noneMatch(Character::isDigit)) {
            return "Le mot de passe doit contenir au moins un chiffre";
        }
        if (password.chars().noneMatch(c -> !Character.isLetterOrDigit(c) && !Character.isWhitespace(c))) {
            return "Le mot de passe doit contenir au moins un caractère spécial";
        }
        return null;
    }
}