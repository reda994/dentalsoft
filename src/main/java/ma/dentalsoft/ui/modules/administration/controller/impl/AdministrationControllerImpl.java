package ma.dentalsoft.ui.modules.administration.controller.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import ma.dentalsoft.domain.cabinet.CabinetMedical;
import ma.dentalsoft.domain.finance.Charge;
import ma.dentalsoft.dto.cabinet.request.CabinetUpdateRequest;
import ma.dentalsoft.dto.cabinet.response.CabinetDto;
import ma.dentalsoft.dto.finance.request.ChargeCreateRequest;
import ma.dentalsoft.dto.finance.response.ChargeDto;
import ma.dentalsoft.dto.finance.response.FinancialPeriodDto;
import ma.dentalsoft.dto.security.admin.RolePrivilegesDto;
import ma.dentalsoft.dto.security.admin.UserAccountDto;
import ma.dentalsoft.dto.security.admin.UserAccountRequest;
import ma.dentalsoft.service.cabinet.api.CabinetService;
import ma.dentalsoft.service.finance.api.ChargeService;
import ma.dentalsoft.service.finance.api.FinancialReportService;
import ma.dentalsoft.service.security.admin.api.RoleAdministrationService;
import ma.dentalsoft.service.security.admin.api.UserAdministrationService;
import ma.dentalsoft.ui.modules.administration.controller.api.AdministrationController;

public final class AdministrationControllerImpl implements AdministrationController {
    private final UserAdministrationService users;
    private final RoleAdministrationService roles;
    private final CabinetService cabinet;
    private final ChargeService charges;
    private final FinancialReportService reports;

    public AdministrationControllerImpl(UserAdministrationService users,
            RoleAdministrationService roles, CabinetService cabinet,
            ChargeService charges, FinancialReportService reports) {
        this.users = users;
        this.roles = roles;
        this.cabinet = cabinet;
        this.charges = charges;
        this.reports = reports;
    }

    @Override public List<UserAccountDto> listAccounts() { return users.listAccounts(); }
    @Override public UserAccountDto createAccount(UserAccountRequest request) { return users.create(request); }
    @Override public UserAccountDto updateAccount(UserAccountRequest request) { return users.update(request); }
    @Override public void setAccountActive(long userId, boolean active) { users.setActive(userId, active); }
    @Override public List<RolePrivilegesDto> listRoles() { return roles.listRoles(); }
    @Override public void updateRole(long roleId, String label, Set<String> privileges) {
        roles.updateRole(roleId, label, privileges);
    }
    @Override public CabinetDto getCabinet() { return toDto(cabinet.get()); }
    @Override public CabinetDto updateCabinet(CabinetUpdateRequest request) { return toDto(cabinet.update(request)); }
    @Override public ChargeDto createCharge(ChargeCreateRequest request) { return toDto(charges.create(request)); }
    @Override public List<ChargeDto> listCharges(LocalDateTime from, LocalDateTime to) {
        return charges.list(from, to).stream().map(this::toDto).toList();
    }
    @Override public FinancialPeriodDto financialReport(LocalDateTime from, LocalDateTime to) {
        return reports.forPeriod(from, to);
    }
    private CabinetDto toDto(CabinetMedical cabinet) {
        return new CabinetDto(cabinet.id(), cabinet.nom(), cabinet.adresse(), cabinet.telephone(),
                cabinet.email(), cabinet.logoPath());
    }
    private ChargeDto toDto(Charge charge) {
        return new ChargeDto(charge.id(), charge.title(), charge.description(), charge.amount(), charge.date());
    }
}