package ma.dentalsoft.service.indicateurs.impl;

import ma.dentalsoft.repository.api.indicateurs.RdvIndicateursRepo;
import ma.dentalsoft.service.indicateurs.api.RdvActivityService;

import java.time.LocalDate;

public class RdvActivityServiceImpl implements RdvActivityService {
    private final RdvIndicateursRepo rdvIndicateursRepo;

    public RdvActivityServiceImpl(RdvIndicateursRepo rdvIndicateursRepo) {
        this.rdvIndicateursRepo = rdvIndicateursRepo;
    }

    @Override public long countRdvDuJour(LocalDate date) { return rdvIndicateursRepo.countRdvDuJour(date); }
    @Override public long countFileAttente(LocalDate date) { return rdvIndicateursRepo.countFileAttente(date); }
    @Override public long countPatientsRecus(LocalDate dateDebut, LocalDate dateFin) {
        return rdvIndicateursRepo.countPatientsRecus(dateDebut, dateFin);
    }
}
