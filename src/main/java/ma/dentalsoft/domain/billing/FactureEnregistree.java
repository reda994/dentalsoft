package ma.dentalsoft.domain.billing;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FactureEnregistree(long id, long idConsultation, long idPatient, String patient,
                                String numero, LocalDateTime date, Statut statut,
                                BigDecimal total, BigDecimal paye, String motifAnnulation) {
    public enum Statut { BROUILLON, VALIDEE, ANNULEE }

    public BigDecimal reste() {
        return statut == Statut.VALIDEE ? total.subtract(paye) : BigDecimal.ZERO.setScale(2);
    }
}
