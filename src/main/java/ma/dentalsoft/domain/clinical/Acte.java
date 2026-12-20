
package ma.dentalsoft.domain.clinical;

import java.math.BigDecimal;

public class Acte {

    private Long idActe;
    private String libelle;
    private String categorie;
    private BigDecimal prixBase;
    private boolean actif;

    // Constructeur vide
    public Acte() {
        this.actif = true;
        this.prixBase = BigDecimal.ZERO;
    }

    // Constructeur complet
    public Acte(Long idActe, String libelle,
                String categorie, BigDecimal prixBase,
                boolean actif) {

        this.idActe = idActe;
        this.libelle = libelle;
        this.categorie = categorie;
        this.prixBase = prixBase;
        this.actif = actif;
    }

    // Getters et Setters

    public Long getIdActe() {
        return idActe;
    }

    public void setIdActe(Long idActe) {
        this.idActe = idActe;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public String getCategorie() {
        return categorie;
    }

    public void setCategorie(String categorie) {
        this.categorie = categorie;
    }

    public BigDecimal getPrixBase() {
        return prixBase;
    }

    public void setPrixBase(BigDecimal prixBase) {
        this.prixBase = prixBase;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }
}

