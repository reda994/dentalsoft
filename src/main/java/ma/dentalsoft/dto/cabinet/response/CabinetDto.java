package ma.dentalsoft.dto.cabinet.response;

public record CabinetDto(int id, String nom, String adresse, String telephone,
                         String email, String logoPath) { }