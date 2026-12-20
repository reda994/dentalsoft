package ma.dentalsoft.service.billing.api;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface PaiementService {
    BigDecimal sumByPeriod(LocalDateTime debutInclus, LocalDateTime finExclue);
}
