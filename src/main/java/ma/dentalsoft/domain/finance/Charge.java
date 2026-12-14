package ma.dentalsoft.domain.finance;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record Charge(Long id, Long authorId, String title, String description, BigDecimal amount, LocalDateTime date) {}
