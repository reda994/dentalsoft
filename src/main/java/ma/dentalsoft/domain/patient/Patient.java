package ma.dentalsoft.domain.patient;

import ma.dentalsoft.domain.enums.Sexe;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Dossier administratif d'un patient. Ne contient aucune donnée clinique. */
public record Patient(Long id, String nom, String prenom, LocalDate dateNaissance, Sexe sexe,
                      String cin, String passeport, String telephone, String email,
                      String adresse, String profession, String groupeSanguin,
                      String mutuelle, String numeroAssurance, String contactUrgenceNom,
                      String contactUrgenceTelephone, boolean archive, LocalDateTime createdAt) {}
