package ma.dentalsoft.repository.api.indicateurs;

import java.time.LocalDate;

public interface RdvIndicateursRepo {
    long countRdvDuJour(LocalDate date);
    long countFileAttente(LocalDate date);
    long countPatientsRecus(LocalDate dateDebut, LocalDate dateFin);
}
