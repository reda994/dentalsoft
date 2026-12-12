package ma.dentalsoft.service.indicateurs.api;

import ma.dentalsoft.domain.indicateurs.IndicateursDashboardDTO;

import java.time.LocalDate;

public interface IndicateursService {
    IndicateursDashboardDTO getDashboard(LocalDate dateDebut, LocalDate dateFin);
}
