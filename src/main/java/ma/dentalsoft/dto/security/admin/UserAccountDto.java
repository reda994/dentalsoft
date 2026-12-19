package ma.dentalsoft.dto.security.admin;

import java.math.BigDecimal;
import java.time.LocalDate;
import ma.dentalsoft.domain.enums.RoleType;
import java.util.Set;

public record UserAccountDto(Long id, String nom, String prenom, String login,
        String email, String telephone, String cin, Set<RoleType> roles, boolean actif,
        String fonction, String matricule, String specialite, String numeroOrdre,
        String grade, String poste, String niveauEtude, String langues,
        String niveauAcces, String perimetreAdministration, LocalDate dateNomination,
        LocalDate dateRecrutement, BigDecimal salaire, BigDecimal prime, Integer soldeConge) {
    public String nomComplet() { return ((prenom == null ? "" : prenom) + " " + (nom == null ? "" : nom)).trim(); }
}
