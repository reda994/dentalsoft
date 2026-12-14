package ma.dentalsoft.service.finance.api;
import java.time.LocalDateTime;import ma.dentalsoft.dto.finance.response.FinancialPeriodDto;
public interface FinancialReportService { FinancialPeriodDto forPeriod(LocalDateTime from,LocalDateTime to); }
