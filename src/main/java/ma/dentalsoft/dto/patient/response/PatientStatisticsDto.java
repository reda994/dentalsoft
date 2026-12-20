package ma.dentalsoft.dto.patient.response;

public record PatientStatisticsDto(long men, long women, long children, long total, long addedToday) {}
