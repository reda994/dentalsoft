package ma.dentalsoft.service.indicateurs.impl;

import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.indicateurs.IndicateursDashboardDTO;
import ma.dentalsoft.service.indicateurs.api.ConsultationActivityService;
import ma.dentalsoft.service.indicateurs.api.IndicateursService;
import ma.dentalsoft.service.indicateurs.api.RdvActivityService;
import ma.dentalsoft.service.shared.ServiceException;

import java.time.LocalDate;

public class IndicateursServiceImpl implements IndicateursService {
    private final RdvActivityService rdvActivityService;
    private final ConsultationActivityService consultationActivityService;

    public IndicateursServiceImpl(RdvActivityService rdvActivityService,
                                  ConsultationActivityService consultationActivityService) {
        this.rdvActivityService = rdvActivityService;
        this.consultationActivityService = consultationActivityService;
    }

    @Override
    public IndicateursDashboardDTO getDashboard(LocalDate dateDebut, LocalDate dateFin) {
        requireAllowedRole();
        if (dateDebut == null || dateFin == null) throw new ServiceException("La période est obligatoire");
        if (dateFin.isBefore(dateDebut)) throw new ServiceException("La date de fin doit être égale ou postérieure au début");
        LocalDate today = LocalDate.now();
        return new IndicateursDashboardDTO(dateDebut, dateFin,
                rdvActivityService.countRdvDuJour(today),
                rdvActivityService.countFileAttente(today),
                rdvActivityService.countPatientsRecus(dateDebut, dateFin),
                consultationActivityService.countConsultations(dateDebut, dateFin));
    }

    private void requireAllowedRole() {
        var principal = SessionManager.getSession();
        if (principal == null || (principal.role() != RoleType.MEDECIN && principal.role() != RoleType.SECRETAIRE)) {
            throw new ServiceException("Ces indicateurs sont réservés au médecin et au secrétaire");
        }
    }
}
