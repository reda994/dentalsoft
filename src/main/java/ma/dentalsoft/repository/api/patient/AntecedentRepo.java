package ma.dentalsoft.repository.api.patient;
import ma.dentalsoft.domain.patient.Antecedent;
import ma.dentalsoft.domain.patient.DossierAntecedent;
import java.util.List;
public interface AntecedentRepo {
    List<Antecedent> findActiveCatalog();
    List<Antecedent> findCatalogIncludingInactive();
    Antecedent saveCatalog(Antecedent antecedent);
    boolean isActiveCatalogItem(long antecedentId);
    List<DossierAntecedent> findForDossier(long dossierId, boolean includeInactive);
    void associate(DossierAntecedent association);
    boolean setAssociationActive(long dossierId, long antecedentId, boolean active);
    boolean setCatalogActive(long antecedentId, boolean active);
}
