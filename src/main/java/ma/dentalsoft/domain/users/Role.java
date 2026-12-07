package ma.dentalsoft.domain.users;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalsoft.domain.enums.RoleType;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Role {
    private Long id;
    private String libelle;
    private RoleType type;
    private List<String> privileges = new ArrayList<>();

    public String getDescription() { return libelle; }
    public void setDescription(String d) { this.libelle = d; }
}
