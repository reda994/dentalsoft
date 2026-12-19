package ma.dentalsoft.dto.finance.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ChargeDto(Long id, String title, String description, BigDecimal amount,
                        LocalDateTime date) { }