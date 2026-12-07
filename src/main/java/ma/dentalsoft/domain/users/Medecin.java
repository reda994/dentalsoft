package ma.dentalsoft.domain.users;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Medecin extends Staff {
    private String specialite;
    private String numeroOrdre;
    private String grade;
}
