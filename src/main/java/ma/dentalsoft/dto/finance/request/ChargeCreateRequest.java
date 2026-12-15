package ma.dentalsoft.dto.finance.request;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record ChargeCreateRequest(String title, String description, BigDecimal amount, LocalDateTime date) {}
