-- DentalSoft M5 schema alignment (MySQL 8.0.16+).
-- Apply only through the migration runner against a verified target database.
-- Existing rows are preserved; principle_actif stays nullable here so old
-- medication records are not assigned invented clinical data.

ALTER TABLE medicaments
    ADD COLUMN principe_actif VARCHAR(200) NULL AFTER forme;

ALTER TABLE prescriptions
    ADD CONSTRAINT chk_prescriptions_quantite CHECK (quantite > 0),
    ADD CONSTRAINT chk_prescriptions_duree CHECK (duree_jours > 0);

ALTER TABLE certificats
    ADD CONSTRAINT chk_certificats_dates CHECK (date_fin >= date_debut);

-- Before making principe_actif NOT NULL in a later migration, review and
-- populate legacy medication rows with clinically correct values.
-- Existing null certificate motives are deliberately retained. New writes
-- are validated by CertificatServiceImpl.
