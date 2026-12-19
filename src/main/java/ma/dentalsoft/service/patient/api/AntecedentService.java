package ma.dentalsoft.service.patient.api;
import ma.dentalsoft.domain.patient.Antecedent;
import ma.dentalsoft.domain.patient.DossierAntecedent;
import ma.dentalsoft.dto.patient.request.AntecedentCatalogRequest;
import java.util.List;
public interface AntecedentService {
    List<Antecedent> activeCatalog();
    List<Antecedent> catalogIncludingInactive();
    Antecedent createCatalogItem(AntecedentCatalogRequest request);
    Antecedent updateCatalogItem(long antecedentId, AntecedentCatalogRequest request);
    List<DossierAntecedent> forPatient(long patientId, boolean includeInactive);
    void associate(long patientId, long antecedentId, String risk, String comment);
    void deactivateAssociation(long patientId, long antecedentId);
    void deactivateCatalogItem(long antecedentId);
    void setCatalogItemActive(long antecedentId, boolean active);
}
