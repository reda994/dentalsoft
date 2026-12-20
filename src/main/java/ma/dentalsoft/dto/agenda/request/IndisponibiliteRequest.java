package ma.dentalsoft.dto.agenda.request;

import java.time.LocalDateTime;

public record IndisponibiliteRequest(Long medecinId, LocalDateTime debut, LocalDateTime fin, String motif) { }
