package ma.dentalsoft.repository.api.finance;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalsoft.domain.finance.Charge;
public interface ChargeRepo { Charge save(Charge charge); List<Charge> findByPeriod(LocalDateTime from, LocalDateTime to); }
