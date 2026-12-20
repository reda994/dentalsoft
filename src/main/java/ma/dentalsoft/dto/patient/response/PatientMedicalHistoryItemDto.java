package ma.dentalsoft.dto.patient.response;

import java.time.LocalDateTime;

public record PatientMedicalHistoryItemDto(LocalDateTime date, String type, String titre, String details, String statut) {}
