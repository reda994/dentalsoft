package ma.dentalsoft.service.indicateurs.api;

import java.time.LocalDate;

public interface RdvActivityService {
    long countRdvDuJour(LocalDate date);
    long countFileAttente(LocalDate date);
    long countPatientsRecus(LocalDate dateDebut, LocalDate dateFin);
}
