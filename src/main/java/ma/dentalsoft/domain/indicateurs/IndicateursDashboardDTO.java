package ma.dentalsoft.domain.indicateurs;

import java.time.LocalDate;

public record IndicateursDashboardDTO(
        LocalDate dateDebut,
        LocalDate dateFin,
        long rdvDuJour,
        long fileAttente,
        long patientsRecus,
        long consultations
) {}
