package ma.dentalsoft.domain.billing;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Paiement(long id, long idFacture, long idAuteur, String reference,
                       LocalDateTime date, BigDecimal montant, Mode mode) {
    public enum Mode { ESPECES, CARTE, CHEQUE, VIREMENT, AUTRE }
}
