package ma.dentalsoft.dto.security.authentication;

import java.time.LocalDate;
import ma.dentalsoft.domain.enums.Sexe;

/** Informations personnelles modifiables par l'utilisateur connecté. */
public record UserProfileUpdateRequest(String nom, String prenom, String email, String adresse,
                                       String cin, String telephone, Sexe sexe,
                                       LocalDate dateNaissance, String avatar) { }
