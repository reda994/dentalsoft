package ma.dentalsoft.ui.modules.indicateurs.controller.api;

import ma.dentalsoft.domain.indicateurs.IndicateursDashboardDTO;

import java.time.LocalDate;

public interface IndicateursController {
    IndicateursDashboardDTO getDashboard(LocalDate dateDebut, LocalDate dateFin);
}
