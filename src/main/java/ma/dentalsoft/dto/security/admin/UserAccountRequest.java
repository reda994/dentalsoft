package ma.dentalsoft.dto.security.admin;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.enums.Sexe;

public record UserAccountRequest(Long id, String nom, String prenom, String email,
        String login, String password, String telephone, String cin, Sexe sexe,
        Set<RoleType> roles, boolean actif, String fonction, String matricule,
        String specialite, String numeroOrdre, String grade, String poste,
        String niveauEtude, String langues, String niveauAcces,
        String perimetreAdministration, LocalDate dateRecrutement,
        LocalDate dateNomination, BigDecimal salaire, BigDecimal prime, Integer soldeConge) {}
