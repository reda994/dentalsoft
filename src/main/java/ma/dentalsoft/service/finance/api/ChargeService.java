package ma.dentalsoft.service.finance.api;
import java.time.LocalDateTime;import java.util.List;
import ma.dentalsoft.domain.finance.Charge;import ma.dentalsoft.dto.finance.request.ChargeCreateRequest;
public interface ChargeService { Charge create(ChargeCreateRequest request); List<Charge> list(LocalDateTime from,LocalDateTime to); }
