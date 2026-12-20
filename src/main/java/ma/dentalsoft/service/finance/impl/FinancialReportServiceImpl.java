package ma.dentalsoft.service.finance.impl;

import java.time.LocalDateTime;
import ma.dentalsoft.dto.finance.response.FinancialPeriodDto;
import ma.dentalsoft.repository.api.finance.FinancialReportRepo;
import ma.dentalsoft.service.billing.api.PaiementService;
import ma.dentalsoft.service.finance.api.FinancialReportService;
import ma.dentalsoft.service.security.authorization.api.AuthorizationService;
import ma.dentalsoft.service.shared.exception.ServiceException;

public final class FinancialReportServiceImpl implements FinancialReportService {
    private final FinancialReportRepo repo;
    private final AuthorizationService authorization;
    private final PaiementService payments;

    public FinancialReportServiceImpl(FinancialReportRepo repo, AuthorizationService authorization,
                                      PaiementService payments) {
        this.repo = repo;
        this.authorization = authorization;
        this.payments = payments;
    }

    @Override
    public FinancialPeriodDto forPeriod(LocalDateTime from, LocalDateTime to) {
        authorization.requirePrivilege("BILLING_READ");
        if (from == null || to == null || !to.isAfter(from)) throw new ServiceException("Période invalide");
        var paid = payments.sumByPeriod(from, to);
        var charges = repo.expenses(from, to);
        return new FinancialPeriodDto(from, to, paid, charges, paid.subtract(charges));
    }
}
