package ma.dentalsoft.domain.users;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Staff extends Utilisateur {
    private BigDecimal salaire;
    private BigDecimal prime;
    private LocalDate dateRecrutement;
    private Integer soldeConge = 0;
    private String matricule;
    private String fonction;
}
