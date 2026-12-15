
package ma.dentalsoft.domain.clinical;

import java.time.LocalDateTime;

public class Consultation {

    private Long idConsultation;
    private Long idDossier;
    private Long idMedecin;
    private Long idRdv;
    private LocalDateTime dateConsultation;
    private String observation;
    private String statut;

    // Constructeur vide
    public Consultation() {
        this.statut = "BROUILLON";
    }

    // Constructeur complet
    public Consultation(Long idConsultation, Long idDossier,
                        Long idMedecin, Long idRdv,
                        LocalDateTime dateConsultation,
                        String observation, String statut) {

        this.idConsultation = idConsultation;
        this.idDossier = idDossier;
        this.idMedecin = idMedecin;
        this.idRdv = idRdv;
        this.dateConsultation = dateConsultation;
        this.observation = observation;
        this.statut = statut;
    }

    // Getters et Setters

    public Long getIdConsultation() {
        return idConsultation;
    }

    public void setIdConsultation(Long idConsultation) {
        this.idConsultation = idConsultation;
    }

    public Long getIdDossier() {
        return idDossier;
    }

    public void setIdDossier(Long idDossier) {
        this.idDossier = idDossier;
    }

    public Long getIdMedecin() {
        return idMedecin;
    }

    public void setIdMedecin(Long idMedecin) {
        this.idMedecin = idMedecin;
    }

    public Long getIdRdv() {
        return idRdv;
    }

    public void setIdRdv(Long idRdv) {
        this.idRdv = idRdv;
    }

    public LocalDateTime getDateConsultation() {
        return dateConsultation;
    }

    public void setDateConsultation(LocalDateTime dateConsultation) {
        this.dateConsultation = dateConsultation;
    }

    public String getObservation() {
        return observation;
    }

    public void setObservation(String observation) {
        this.observation = observation;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }
}
