package ma.dentalsoft.service.billing.impl;

import ma.dentalsoft.domain.billing.Facture;
import ma.dentalsoft.service.billing.api.ConsultationFacturableSource;
import ma.dentalsoft.service.billing.api.FactureService;

import java.util.Objects;

public class FactureServiceImpl implements FactureService {

    private final ConsultationFacturableSource consultations;

    public FactureServiceImpl(ConsultationFacturableSource consultations) {
        this.consultations = Objects.requireNonNull(consultations, "consultations");
    }

    @Override
    public Facture preparerFacture(long idConsultation) {
        if (idConsultation <= 0) {
            throw new IllegalArgumentException("L'identifiant de consultation est invalide.");
        }
        var lignes = consultations.trouverInterventionsValidees(idConsultation)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Aucune consultation validée et accessible pour cet identifiant."));
        return new Facture(idConsultation, lignes);
    }
}
