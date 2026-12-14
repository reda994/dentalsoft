package ma.dentalsoft.repository.api.finance;
import java.math.BigDecimal;import java.time.LocalDateTime;
public interface FinancialReportRepo { BigDecimal payments(LocalDateTime from,LocalDateTime to); BigDecimal expenses(LocalDateTime from,LocalDateTime to); }
