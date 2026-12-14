package ma.dentalsoft.service.billing.api;

import java.math.BigDecimal;

public record SituationFinanciereDTO(BigDecimal facture, BigDecimal paye, BigDecimal reste,
                                     long facturesPayees, long facturesImpayees) {}
