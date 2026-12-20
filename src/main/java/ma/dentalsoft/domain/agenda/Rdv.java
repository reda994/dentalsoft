package ma.dentalsoft.domain.agenda;

import ma.dentalsoft.domain.enums.StatutRdv;
import java.time.LocalDateTime;

public record Rdv(Long id, Long dossierId, Long medecinId, LocalDateTime debut, LocalDateTime fin,
                  String motif, StatutRdv statut, LocalDateTime arriveeAt) { }
