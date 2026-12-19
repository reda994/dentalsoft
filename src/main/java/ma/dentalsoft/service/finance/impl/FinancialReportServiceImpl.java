package ma.dentalsoft.service.finance.impl;
import java.math.BigDecimal;import java.time.LocalDateTime;
import ma.dentalsoft.dto.finance.response.FinancialPeriodDto;import ma.dentalsoft.repository.api.finance.FinancialReportRepo;
import ma.dentalsoft.service.finance.api.FinancialReportService;import ma.dentalsoft.service.security.authorization.api.AuthorizationService;import ma.dentalsoft.service.shared.exception.ServiceException;
public final class FinancialReportServiceImpl implements FinancialReportService {
    private final FinancialReportRepo repo;private final AuthorizationService authorization;
    public FinancialReportServiceImpl(FinancialReportRepo r,AuthorizationService a){repo=r;authorization=a;}
    @Override public FinancialPeriodDto forPeriod(LocalDateTime from,LocalDateTime to){authorization.requirePrivilege("FINANCIAL_REPORT_READ");if(from==null||to==null||!to.isAfter(from))throw new ServiceException("Période invalide");BigDecimal paid=repo.payments(from,to),charges=repo.expenses(from,to);return new FinancialPeriodDto(from,to,paid,charges,paid.subtract(charges));}
}
