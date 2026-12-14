package ma.dentalsoft.service.billing.api;

import ma.dentalsoft.domain.billing.LigneFacture;

import java.util.List;
import java.util.Optional;

@FunctionalInterface
public interface ConsultationFacturableSource {

    /**
     * Renvoie les interventions d'une consultation validée et accessible.
     * Une consultation absente, non validée ou inaccessible donne un résultat vide.
     */
    Optional<List<LigneFacture>> trouverInterventionsValidees(long idConsultation);
}
