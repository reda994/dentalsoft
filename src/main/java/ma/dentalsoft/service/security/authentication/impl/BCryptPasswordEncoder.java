package ma.dentalsoft.service.security.authentication.impl;


import ma.dentalsoft.service.security.authentication.api.PasswordEncoder;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.shared.consoleLog.ConsoleLogger;
import org.mindrot.jbcrypt.BCrypt;

public class BCryptPasswordEncoder implements PasswordEncoder {

    private final int strength;

    /**
     * Crée l'encodeur avec un coût BCrypt de 10.
     */
    public BCryptPasswordEncoder() {
        this(10); // coût par défaut
    }

    /**
     * Crée l'encodeur avec le coût BCrypt demandé (au moins 10).
     *
     * @param strength facteur de coût compris entre 10 et 31
     */
    public BCryptPasswordEncoder(int strength) {
        if (strength < 10 || strength > 31) {
            throw new ServiceException("La force BCrypt doit être comprise entre 10 et 31");
        }
        this.strength = strength;
    }

    /** {@inheritDoc} */
    @Override
    public String encode(CharSequence rawPassword) {
        ConsoleLogger.info("Call for Form Password Encoder Service to encode password...");
        if (rawPassword == null) {
            throw new ServiceException("Le mot de passe à encoder ne doit pas être null");
        }
        String salt = BCrypt.gensalt(strength);
        return BCrypt.hashpw(rawPassword.toString(), salt);
    }

    /** {@inheritDoc} */
    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {

        ConsoleLogger.info("Call for Form Password Encoder Service to matches passwords...");
        if (rawPassword == null || encodedPassword == null || encodedPassword.isBlank()) {
            return false;
        }
        try {
            return BCrypt.checkpw(rawPassword.toString(), encodedPassword);
        } catch (IllegalArgumentException e) {
            ConsoleLogger.error("Hash BCrypt invalide");
            return false;
        }
    }


}
