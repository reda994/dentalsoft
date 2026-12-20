package ma.dentalsoft.service.ordonnances.impl;

import ma.dentalsoft.service.ordonnances.api.ConsultationLookup;

/**
 * Adaptateur temporaire en attendant le service de consultations.
 * La clé étrangère MySQL reste la validation finale de l'identifiant.
 */
public class FakeConsultationLookup implements ConsultationLookup {
    @Override
    public boolean exists(Long consultationId) {
        return consultationId != null && consultationId > 0;
    }
}
