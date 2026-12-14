package ma.dentalsoft.dto.security.authentication;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.enums.Sexe;

public record UserProfileDto(
        Long id,
        String nom,
        String prenom,
        String email,
        String adresse,
        String cin,
        String telephone,
        Sexe sexe,
        String login,
        LocalDate dateNaissance,
        String avatar,
        RoleType role,
        List<RoleType> roles,
        LocalDateTime derniereConnexion,
        LocalDateTime debutSession,
        List<String> privileges,
        Map<String, String> informationsProfessionnelles
) {
    public String getNomComplet() {
        String n = nom != null ? nom : "";
        String p = prenom != null ? prenom : "";
        return (n + " " + p).trim();
    }
}
