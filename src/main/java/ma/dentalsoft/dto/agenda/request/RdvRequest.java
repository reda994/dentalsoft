package ma.dentalsoft.dto.agenda.request;

import java.time.LocalDateTime;

public record RdvRequest(Long dossierId, Long medecinId, LocalDateTime debut, LocalDateTime fin, String motif) { }
