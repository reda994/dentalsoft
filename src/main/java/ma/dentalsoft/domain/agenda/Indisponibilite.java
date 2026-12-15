package ma.dentalsoft.domain.agenda;

import java.time.LocalDateTime;

public record Indisponibilite(Long id, Long medecinId, LocalDateTime debut, LocalDateTime fin,
                              String motif, boolean actif) { }
