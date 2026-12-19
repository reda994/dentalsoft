package ma.dentalsoft.ui.modules.indicateurs.controller.impl;

import ma.dentalsoft.domain.indicateurs.IndicateursDashboardDTO;
import ma.dentalsoft.service.indicateurs.api.IndicateursService;
import ma.dentalsoft.ui.modules.indicateurs.controller.api.IndicateursController;

import java.time.LocalDate;

public class IndicateursControllerImpl implements IndicateursController {
    private final IndicateursService indicateursService;

    public IndicateursControllerImpl(IndicateursService indicateursService) {
        this.indicateursService = indicateursService;
    }

    @Override
    public IndicateursDashboardDTO getDashboard(LocalDate dateDebut, LocalDate dateFin) {
        return indicateursService.getDashboard(dateDebut, dateFin);
    }
}
