package ma.dentalsoft.dto.finance.response;
import java.math.BigDecimal;import java.time.LocalDateTime;
public record FinancialPeriodDto(LocalDateTime from,LocalDateTime to,BigDecimal receipts,BigDecimal expenses,BigDecimal balance) {}
