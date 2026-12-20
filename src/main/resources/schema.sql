CREATE DATABASE IF NOT EXISTS dentalsoft_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE dentalsoft_db;

CREATE TABLE IF NOT EXISTS cabinet_medical (
    id_cabinet TINYINT UNSIGNED NOT NULL DEFAULT 1,
    nom VARCHAR(150) NOT NULL,
    adresse VARCHAR(255),
    telephone VARCHAR(30),
    email VARCHAR(190),
    logo_path VARCHAR(500),
    CONSTRAINT pk_cabinet_medical PRIMARY KEY (id_cabinet),
    CONSTRAINT uk_cabinet_email UNIQUE (email),
    CONSTRAINT chk_cabinet_unique CHECK (id_cabinet = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS utilisateurs (
    id_utilisateur BIGINT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    email VARCHAR(190) NOT NULL,
    adresse VARCHAR(255),
    cin VARCHAR(30),
    tel VARCHAR(30),
    sexe ENUM('HOMME', 'FEMME'),
    login VARCHAR(60) NOT NULL,
    mot_de_passe_hash VARCHAR(255) NOT NULL,
    last_login_date DATETIME,
    date_naissance DATE,
    avatar VARCHAR(500),
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_utilisateurs PRIMARY KEY (id_utilisateur),
    CONSTRAINT uk_utilisateurs_email UNIQUE (email),
    CONSTRAINT uk_utilisateurs_login UNIQUE (login),
    CONSTRAINT uk_utilisateurs_cin UNIQUE (cin),
    KEY idx_utilisateurs_nom_prenom (nom, prenom),
    KEY idx_utilisateurs_actif (actif)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS roles (
    id_role BIGINT NOT NULL AUTO_INCREMENT,
    libelle VARCHAR(100) NOT NULL,
    type ENUM('ADMIN', 'MEDECIN', 'SECRETAIRE') NOT NULL,
    CONSTRAINT pk_roles PRIMARY KEY (id_role),
    CONSTRAINT uk_roles_libelle UNIQUE (libelle),
    CONSTRAINT uk_roles_type UNIQUE (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS privileges (
    id_privilege BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(100) NOT NULL,
    libelle VARCHAR(150) NOT NULL,
    CONSTRAINT pk_privileges PRIMARY KEY (id_privilege),
    CONSTRAINT uk_privileges_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS utilisateur_roles (
    id_utilisateur BIGINT NOT NULL,
    id_role BIGINT NOT NULL,
    CONSTRAINT pk_utilisateur_roles PRIMARY KEY (id_utilisateur, id_role),
    CONSTRAINT fk_utilisateur_roles_utilisateur FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateurs (id_utilisateur) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_utilisateur_roles_role FOREIGN KEY (id_role)
        REFERENCES roles (id_role) ON DELETE RESTRICT ON UPDATE RESTRICT,
    KEY idx_utilisateur_roles_role (id_role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS role_privileges (
    id_role BIGINT NOT NULL,
    id_privilege BIGINT NOT NULL,
    CONSTRAINT pk_role_privileges PRIMARY KEY (id_role, id_privilege),
    CONSTRAINT fk_role_privileges_role FOREIGN KEY (id_role)
        REFERENCES roles (id_role) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_role_privileges_privilege FOREIGN KEY (id_privilege)
        REFERENCES privileges (id_privilege) ON DELETE RESTRICT ON UPDATE RESTRICT,
    KEY idx_role_privileges_privilege (id_privilege)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS administrateurs (
    id_utilisateur BIGINT NOT NULL,
    niveau_acces VARCHAR(80) NOT NULL DEFAULT 'ADMIN',
    perimetre_administration VARCHAR(255),
    date_nomination DATE,
    CONSTRAINT pk_administrateurs PRIMARY KEY (id_utilisateur),
    CONSTRAINT fk_administrateurs_utilisateur FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateurs (id_utilisateur) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS staff (
    id_utilisateur BIGINT NOT NULL,
    salaire DECIMAL(12,2),
    prime DECIMAL(12,2),
    date_recrutement DATE,
    solde_conge INT NOT NULL DEFAULT 0,
    matricule VARCHAR(40),
    fonction VARCHAR(120),
    CONSTRAINT pk_staff PRIMARY KEY (id_utilisateur),
    CONSTRAINT uk_staff_matricule UNIQUE (matricule),
    CONSTRAINT fk_staff_utilisateur FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateurs (id_utilisateur) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_staff_salaire CHECK (salaire IS NULL OR salaire >= 0),
    CONSTRAINT chk_staff_prime CHECK (prime IS NULL OR prime >= 0),
    CONSTRAINT chk_staff_conge CHECK (solde_conge >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS medecins (
    id_utilisateur BIGINT NOT NULL,
    specialite VARCHAR(150) NOT NULL,
    numero_ordre VARCHAR(80) NOT NULL,
    grade VARCHAR(100),
    CONSTRAINT pk_medecins PRIMARY KEY (id_utilisateur),
    CONSTRAINT uk_medecins_numero_ordre UNIQUE (numero_ordre),
    CONSTRAINT fk_medecins_staff FOREIGN KEY (id_utilisateur)
        REFERENCES staff (id_utilisateur) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS secretaires (
    id_utilisateur BIGINT NOT NULL,
    poste VARCHAR(120) NOT NULL,
    niveau_etude VARCHAR(120),
    langues VARCHAR(255),
    CONSTRAINT pk_secretaires PRIMARY KEY (id_utilisateur),
    CONSTRAINT fk_secretaires_staff FOREIGN KEY (id_utilisateur)
        REFERENCES staff (id_utilisateur) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS patients (
    id_patient BIGINT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    date_naissance DATE NOT NULL,
    sexe ENUM('HOMME', 'FEMME'),
    cin VARCHAR(30),
    passeport VARCHAR(50),
    telephone VARCHAR(30),
    email VARCHAR(190),
    adresse VARCHAR(255),
    profession VARCHAR(120),
    groupe_sanguin ENUM(
        'A_POSITIF', 'A_NEGATIF',
        'B_POSITIF', 'B_NEGATIF',
        'AB_POSITIF', 'AB_NEGATIF',
        'O_POSITIF', 'O_NEGATIF',
        'INCONNU'
    ) NOT NULL DEFAULT 'INCONNU',
    mutuelle VARCHAR(150),
    numero_assurance VARCHAR(100),
    contact_urgence_nom VARCHAR(200),
    contact_urgence_telephone VARCHAR(30),
    archive BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_patients PRIMARY KEY (id_patient),
    CONSTRAINT uk_patients_cin UNIQUE (cin),
    CONSTRAINT uk_patients_passeport UNIQUE (passeport),
    KEY idx_patients_nom_prenom (nom, prenom),
    KEY idx_patients_telephone (telephone),
    KEY idx_patients_archive (archive)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dossiers_medicaux (
    id_dossier BIGINT NOT NULL AUTO_INCREMENT,
    numero_dossier VARCHAR(30) NOT NULL,
    id_patient BIGINT NOT NULL,
    id_medecin_createur BIGINT,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_derniere_mise_a_jour DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_dossiers_medicaux PRIMARY KEY (id_dossier),
    CONSTRAINT uk_dossiers_medicaux_numero UNIQUE (numero_dossier),
    CONSTRAINT uk_dossiers_medicaux_patient UNIQUE (id_patient),
    CONSTRAINT fk_dossiers_medicaux_patient FOREIGN KEY (id_patient)
        REFERENCES patients (id_patient) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_dossiers_medicaux_medecin FOREIGN KEY (id_medecin_createur)
        REFERENCES medecins (id_utilisateur) ON DELETE RESTRICT ON UPDATE RESTRICT,
    KEY idx_dossiers_medicaux_medecin (id_medecin_createur)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS antecedents (
    id_antecedent BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(80) NOT NULL,
    type ENUM(
        'CONTRE_INDICATION', 'ALLERGIE', 'MALADIE_CHRONIQUE',
        'MALADIE_HEREDITAIRE', 'TRAITEMENT_EN_COURS', 'CHIRURGIE_ANTERIEURE',
        'HABITUDE_A_RISQUE', 'AUTRE'
    ) NOT NULL,
    libelle VARCHAR(200) NOT NULL,
    description VARCHAR(500),
    priorite ENUM('CRITIQUE', 'ELEVEE', 'MOYENNE', 'FAIBLE') NOT NULL DEFAULT 'MOYENNE',
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_antecedents PRIMARY KEY (id_antecedent),
    CONSTRAINT uk_antecedents_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dossier_antecedents (
    id_dossier BIGINT NOT NULL,
    id_antecedent BIGINT NOT NULL,
    niveau_risque ENUM('CRITIQUE', 'ELEVEE', 'MOYENNE', 'FAIBLE') NOT NULL,
    commentaire VARCHAR(500),
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_association DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_dossier_antecedents PRIMARY KEY (id_dossier, id_antecedent),
    CONSTRAINT fk_dossier_antecedents_dossier FOREIGN KEY (id_dossier)
        REFERENCES dossiers_medicaux (id_dossier) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_dossier_antecedents_antecedent FOREIGN KEY (id_antecedent)
        REFERENCES antecedents (id_antecedent) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS rdv (
    id_rdv BIGINT NOT NULL AUTO_INCREMENT,
    id_dossier BIGINT NOT NULL,
    id_medecin BIGINT NOT NULL,
    debut DATETIME NOT NULL,
    fin DATETIME NOT NULL,
    motif VARCHAR(500),
    statut ENUM('PLANIFIE', 'CONFIRME', 'ARRIVE', 'EN_COURS', 'TERMINE', 'ANNULE', 'ABSENT') NOT NULL DEFAULT 'PLANIFIE',
    arrivee_at DATETIME,
    CONSTRAINT pk_rdv PRIMARY KEY (id_rdv),
    CONSTRAINT fk_rdv_dossier FOREIGN KEY (id_dossier)
        REFERENCES dossiers_medicaux (id_dossier) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_rdv_medecin FOREIGN KEY (id_medecin)
        REFERENCES medecins (id_utilisateur) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_rdv_dates CHECK (fin > debut),
    KEY idx_rdv_medecin_periode (id_medecin, debut, fin)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS indisponibilites (
    id_indisponibilite BIGINT NOT NULL AUTO_INCREMENT,
    id_medecin BIGINT NOT NULL,
    debut DATETIME NOT NULL,
    fin DATETIME NOT NULL,
    motif VARCHAR(500),
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_indisponibilites PRIMARY KEY (id_indisponibilite),
    CONSTRAINT fk_indisponibilites_medecin FOREIGN KEY (id_medecin)
        REFERENCES medecins (id_utilisateur) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_indisponibilites_dates CHECK (fin > debut)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS consultations (
    id_consultation BIGINT NOT NULL AUTO_INCREMENT,
    id_dossier BIGINT NOT NULL,
    id_medecin BIGINT NOT NULL,
    id_rdv BIGINT,
    date_consultation DATETIME NOT NULL,
    observation TEXT,
    statut ENUM('BROUILLON', 'VALIDEE') NOT NULL DEFAULT 'BROUILLON',
    CONSTRAINT pk_consultations PRIMARY KEY (id_consultation),
    CONSTRAINT uk_consultations_rdv UNIQUE (id_rdv),
    CONSTRAINT fk_consultations_dossier FOREIGN KEY (id_dossier)
        REFERENCES dossiers_medicaux (id_dossier) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_consultations_medecin FOREIGN KEY (id_medecin)
        REFERENCES medecins (id_utilisateur) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_consultations_rdv FOREIGN KEY (id_rdv)
        REFERENCES rdv (id_rdv) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS actes (
    id_acte BIGINT NOT NULL AUTO_INCREMENT,
    libelle VARCHAR(200) NOT NULL,
    categorie VARCHAR(120) NOT NULL,
    prix_base DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_actes PRIMARY KEY (id_acte),
    CONSTRAINT chk_actes_prix CHECK (prix_base >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS interventions (
    id_intervention BIGINT NOT NULL AUTO_INCREMENT,
    id_consultation BIGINT NOT NULL,
    id_acte BIGINT NOT NULL,
    libelle_acte_snapshot VARCHAR(200) NOT NULL,
    dent VARCHAR(20),
    quantite INT NOT NULL DEFAULT 1,
    prix_unitaire DECIMAL(12,2) NOT NULL,
    CONSTRAINT pk_interventions PRIMARY KEY (id_intervention),
    CONSTRAINT fk_interventions_consultation FOREIGN KEY (id_consultation)
        REFERENCES consultations (id_consultation) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_interventions_acte FOREIGN KEY (id_acte)
        REFERENCES actes (id_acte) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_interventions_quantite CHECK (quantite > 0),
    CONSTRAINT chk_interventions_prix CHECK (prix_unitaire >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS medicaments (
    id_medicament BIGINT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(200) NOT NULL,
    forme VARCHAR(100),
    principe_actif VARCHAR(200) NOT NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_medicaments PRIMARY KEY (id_medicament)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ordonnances (
    id_ordonnance BIGINT NOT NULL AUTO_INCREMENT,
    id_consultation BIGINT NOT NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_emission DATETIME,
    statut ENUM('BROUILLON', 'EMIS') NOT NULL DEFAULT 'BROUILLON',
    CONSTRAINT pk_ordonnances PRIMARY KEY (id_ordonnance),
    CONSTRAINT fk_ordonnances_consultation FOREIGN KEY (id_consultation)
        REFERENCES consultations (id_consultation) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS prescriptions (
    id_prescription BIGINT NOT NULL AUTO_INCREMENT,
    id_ordonnance BIGINT NOT NULL,
    id_medicament BIGINT NOT NULL,
    nom_medicament_snapshot VARCHAR(200) NOT NULL,
    quantite INT NOT NULL,
    frequence VARCHAR(150) NOT NULL,
    duree_jours INT NOT NULL,
    CONSTRAINT pk_prescriptions PRIMARY KEY (id_prescription),
    CONSTRAINT fk_prescriptions_ordonnance FOREIGN KEY (id_ordonnance)
        REFERENCES ordonnances (id_ordonnance) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_prescriptions_medicament FOREIGN KEY (id_medicament)
        REFERENCES medicaments (id_medicament) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_prescriptions_quantite CHECK (quantite > 0),
    CONSTRAINT chk_prescriptions_duree CHECK (duree_jours > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS certificats (
    id_certificat BIGINT NOT NULL AUTO_INCREMENT,
    id_consultation BIGINT NOT NULL,
    date_debut DATE NOT NULL,
    date_fin DATE NOT NULL,
    motif VARCHAR(500) NOT NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_emission DATETIME,
    statut ENUM('BROUILLON', 'EMIS') NOT NULL DEFAULT 'BROUILLON',
    CONSTRAINT pk_certificats PRIMARY KEY (id_certificat),
    CONSTRAINT fk_certificats_consultation FOREIGN KEY (id_consultation)
        REFERENCES consultations (id_consultation) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_certificats_dates CHECK (date_fin >= date_debut)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS factures (
    id_facture BIGINT NOT NULL AUTO_INCREMENT,
    id_consultation BIGINT NOT NULL,
    numero VARCHAR(50) NOT NULL,
    date_facture DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_validation DATETIME,
    total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    statut ENUM('BROUILLON', 'VALIDEE', 'ANNULEE') NOT NULL DEFAULT 'BROUILLON',
    motif_annulation VARCHAR(500),
    id_consultation_non_annulee BIGINT GENERATED ALWAYS AS (
        CASE WHEN statut = 'ANNULEE' THEN NULL ELSE id_consultation END
    ) STORED,
    CONSTRAINT pk_factures PRIMARY KEY (id_facture),
    CONSTRAINT uk_factures_numero UNIQUE (numero),
    CONSTRAINT uk_factures_consultation_active UNIQUE (id_consultation_non_annulee),
    CONSTRAINT fk_factures_consultation FOREIGN KEY (id_consultation)
        REFERENCES consultations (id_consultation) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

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

CREATE TABLE IF NOT EXISTS paiements (
    id_paiement BIGINT NOT NULL AUTO_INCREMENT,
    id_facture BIGINT NOT NULL,
    id_auteur BIGINT NOT NULL,
    reference VARCHAR(100) NOT NULL,
    date_paiement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    montant DECIMAL(12,2) NOT NULL,
    mode_paiement ENUM('ESPECES', 'CARTE', 'CHEQUE', 'VIREMENT', 'AUTRE') NOT NULL,
    CONSTRAINT pk_paiements PRIMARY KEY (id_paiement),
    CONSTRAINT uk_paiements_reference UNIQUE (reference),
    CONSTRAINT fk_paiements_facture FOREIGN KEY (id_facture)
        REFERENCES factures (id_facture) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_paiements_auteur FOREIGN KEY (id_auteur)
        REFERENCES utilisateurs (id_utilisateur) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS charges (
    id_charge BIGINT NOT NULL AUTO_INCREMENT,
    id_cabinet TINYINT UNSIGNED NOT NULL DEFAULT 1,
    id_auteur BIGINT NOT NULL,
    titre VARCHAR(200) NOT NULL,
    description TEXT,
    montant DECIMAL(12,2) NOT NULL,
    date_charge DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_charges PRIMARY KEY (id_charge),
    CONSTRAINT fk_charges_cabinet FOREIGN KEY (id_cabinet)
        REFERENCES cabinet_medical (id_cabinet) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_charges_auteur FOREIGN KEY (id_auteur)
        REFERENCES utilisateurs (id_utilisateur) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_charges_montant CHECK (montant > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
