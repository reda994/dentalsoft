package ma.dentalsoft.domain.users;

import java.time.LocalDate;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Admin extends Utilisateur {
    private String niveauAcces;
    private String perimetreAdministration;
    private LocalDate dateNomination;
}
