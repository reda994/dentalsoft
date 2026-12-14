package ma.dentalsoft.service.cabinet.api;
import ma.dentalsoft.domain.cabinet.CabinetMedical;
import ma.dentalsoft.dto.cabinet.request.CabinetUpdateRequest;
public interface CabinetService { CabinetMedical get(); CabinetMedical update(CabinetUpdateRequest request); }
