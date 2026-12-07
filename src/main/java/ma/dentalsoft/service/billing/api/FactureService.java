package ma.dentalsoft.service.billing.api;

import ma.dentalsoft.domain.billing.Facture;

public interface FactureService {

    Facture preparerFacture(long idConsultation);
}
