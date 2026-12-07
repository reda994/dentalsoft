package ma.dentalsoft.domain.users;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Secretaire extends Staff {
    private String poste;
    private String niveauEtude;
    private String langues;
}
