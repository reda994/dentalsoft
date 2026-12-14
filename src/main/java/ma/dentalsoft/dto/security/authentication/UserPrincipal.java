package ma.dentalsoft.dto.security.authentication;

import java.time.LocalDateTime;
import java.util.List;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.enums.Sexe;

public record UserPrincipal(
        Long id,
        String nom,
        String email,
        String login,
        RoleType role,
        Sexe sexe,
        List<String> privileges,
        LocalDateTime previousLoginAt,
        LocalDateTime sessionStartedAt,
        List<RoleType> roles
) {
    public String getNomComplet() {
        return nom != null ? nom : login;
    }
}
