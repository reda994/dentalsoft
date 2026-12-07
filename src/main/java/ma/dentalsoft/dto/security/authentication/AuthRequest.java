package ma.dentalsoft.dto.security.authentication;


public record AuthRequest(
        String login,
        String password) {}
