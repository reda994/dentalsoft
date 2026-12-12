package ma.dentalsoft.service.indicateurs.impl;

import ma.dentalsoft.service.indicateurs.api.RdvActivityService;

import java.time.LocalDate;
import java.util.Objects;
import java.util.function.ToLongFunction;
import java.util.function.ToLongBiFunction;

/** Implémentation temporaire de test à remplacer par RdvActivityServiceImpl en production. */
public class FakeRdvActivityService implements RdvActivityService {
    private final ToLongFunction<LocalDate> rdvDuJour;
    private final ToLongFunction<LocalDate> fileAttente;
    private final ToLongBiFunction<LocalDate, LocalDate> patientsRecus;

    public FakeRdvActivityService(ToLongFunction<LocalDate> rdvDuJour, ToLongFunction<LocalDate> fileAttente,
                                  ToLongBiFunction<LocalDate, LocalDate> patientsRecus) {
        this.rdvDuJour = Objects.requireNonNull(rdvDuJour);
        this.fileAttente = Objects.requireNonNull(fileAttente);
        this.patientsRecus = Objects.requireNonNull(patientsRecus);
    }

    @Override public long countRdvDuJour(LocalDate date) { return rdvDuJour.applyAsLong(date); }
    @Override public long countFileAttente(LocalDate date) { return fileAttente.applyAsLong(date); }
    @Override public long countPatientsRecus(LocalDate dateDebut, LocalDate dateFin) {
        return patientsRecus.applyAsLong(dateDebut, dateFin);
    }
}
