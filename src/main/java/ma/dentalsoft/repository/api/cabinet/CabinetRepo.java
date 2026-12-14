package ma.dentalsoft.repository.api.cabinet;

import ma.dentalsoft.domain.cabinet.CabinetMedical;
public interface CabinetRepo { CabinetMedical find(); boolean update(CabinetMedical cabinet); }
