-- Migration M6 à appliquer dans dentalsoft_db après schema.sql.
CREATE TABLE IF NOT EXISTS lignes_facture (
    id_ligne BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_facture BIGINT NOT NULL,
    libelle VARCHAR(200) NOT NULL,
    quantite INT NOT NULL,
    prix_unitaire DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_lignes_facture_facture FOREIGN KEY (id_facture)
        REFERENCES factures (id_facture) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_lignes_facture_quantite CHECK (quantite > 0),
    CONSTRAINT chk_lignes_facture_prix CHECK (prix_unitaire >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
