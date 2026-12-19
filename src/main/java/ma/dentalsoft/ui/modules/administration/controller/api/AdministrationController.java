package ma.dentalsoft.ui.modules.administration.controller.api;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import ma.dentalsoft.dto.cabinet.request.CabinetUpdateRequest;
import ma.dentalsoft.dto.cabinet.response.CabinetDto;
import ma.dentalsoft.dto.finance.request.ChargeCreateRequest;
import ma.dentalsoft.dto.finance.response.ChargeDto;
import ma.dentalsoft.dto.finance.response.FinancialPeriodDto;
import ma.dentalsoft.dto.security.admin.RolePrivilegesDto;
import ma.dentalsoft.dto.security.admin.UserAccountDto;
import ma.dentalsoft.dto.security.admin.UserAccountRequest;

public interface AdministrationController {
    List<UserAccountDto> listAccounts();
    UserAccountDto createAccount(UserAccountRequest request);
    UserAccountDto updateAccount(UserAccountRequest request);
    void setAccountActive(long userId, boolean active);
    List<RolePrivilegesDto> listRoles();
    void updateRole(long roleId, String label, Set<String> privileges);
    CabinetDto getCabinet();
    CabinetDto updateCabinet(CabinetUpdateRequest request);
    ChargeDto createCharge(ChargeCreateRequest request);
    List<ChargeDto> listCharges(LocalDateTime from, LocalDateTime to);
    FinancialPeriodDto financialReport(LocalDateTime from, LocalDateTime to);
}