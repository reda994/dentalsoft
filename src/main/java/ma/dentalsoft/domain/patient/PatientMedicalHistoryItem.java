package ma.dentalsoft.domain.patient;

import java.time.LocalDateTime;

public record PatientMedicalHistoryItem(LocalDateTime date, String type, String titre, String details, String statut) {}
