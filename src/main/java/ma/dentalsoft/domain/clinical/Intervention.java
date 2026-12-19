
package ma.dentalsoft.domain.clinical;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Intervention {

    private Long idIntervention;
    private Long idConsultation;
    private Long idActe;
    private String libelleActeSnapshot;
    private String dent;
    private int quantite;
    private BigDecimal prixUnitaire;

    // Constructeur vide
    public Intervention() {
        this.quantite = 1;
        this.prixUnitaire = BigDecimal.ZERO;
    }

    // Constructeur complet
    public Intervention(Long idIntervention,
                        Long idConsultation,
                        Long idActe,
                        String libelleActeSnapshot,
                        String dent,
                        int quantite,
                        BigDecimal prixUnitaire) {

        this.idIntervention = idIntervention;
        this.idConsultation = idConsultation;
        this.idActe = idActe;
        this.libelleActeSnapshot = libelleActeSnapshot;
        this.dent = dent;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
    }

    // Getters et Setters

    public Long getIdIntervention() {
        return idIntervention;
    }

    public void setIdIntervention(Long idIntervention) {
        this.idIntervention = idIntervention;
    }

    public Long getIdConsultation() {
        return idConsultation;
    }

    public void setIdConsultation(Long idConsultation) {
        this.idConsultation = idConsultation;
    }

    public Long getIdActe() {
        return idActe;
    }

    public void setIdActe(Long idActe) {
        this.idActe = idActe;
    }

    public String getLibelleActeSnapshot() {
        return libelleActeSnapshot;
    }

    public void setLibelleActeSnapshot(String libelleActeSnapshot) {
        this.libelleActeSnapshot = libelleActeSnapshot;
    }

    public String getDent() {
        return dent;
    }

    public void setDent(String dent) {
        this.dent = dent;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = prixUnitaire;
    }

    public BigDecimal getSousTotal() {
        if (prixUnitaire == null) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite)).setScale(2, RoundingMode.HALF_UP);
    }
}
