package ma.dentalsoft.domain.users;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalsoft.domain.enums.Sexe;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Utilisateur {
    private Long id;
    private String nom;
    private String prenom;
    private String email;
    private String adresse;
    private String cin;
    private String tel;
    private Sexe sexe;
    private String login;
    private String motDePasse;
    private LocalDate dateNaissance;
    private LocalDateTime lastLoginDate;
    private String avatar;
    private Role role;
    private Boolean actif = Boolean.TRUE;

    public String getNomComplet() {
        String p = (prenom != null && !prenom.isBlank()) ? prenom.trim() : "";
        String n = (nom != null && !nom.isBlank()) ? nom.trim() : "";
        return (p + " " + n).trim();
    }
}
