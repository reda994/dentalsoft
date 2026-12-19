USE dentalsoft_db;

-- 1. Cabinet unique
INSERT INTO cabinet_medical (id_cabinet, nom, adresse, telephone, email)
VALUES (1, 'YOU SMILE Cabinet Dentaire', '120 Boulevard Zerktouni, Casablanca', '0522001122', 'contact@yousmile.ma')
ON DUPLICATE KEY UPDATE nom=VALUES(nom);

-- 2. Rôles initiaux
INSERT INTO roles (id_role, libelle, type) VALUES
(1, 'Administrateur', 'ADMIN'),
(2, 'Médecin dentiste', 'MEDECIN'),
(3, 'Secrétaire', 'SECRETAIRE')
ON DUPLICATE KEY UPDATE libelle=VALUES(libelle);

-- 3. Privilèges du système
INSERT INTO privileges (id_privilege, code, libelle) VALUES
(1, 'AUTH_SESSION_MANAGE', 'Se connecter et se déconnecter'),
(2, 'PROFILE_SELF_MANAGE', 'Consulter et modifier son propre profil'),
(3, 'USER_MANAGE', 'Gérer les comptes utilisateurs et privilèges'),
(4, 'CABINET_MANAGE', 'Gérer les coordonnées du cabinet'),
(10, 'PATIENT_READ', 'Consulter les fiches administratives des patients'),
(11, 'PATIENT_CREATE', 'Créer une fiche patient'),
(12, 'PATIENT_UPDATE', 'Modifier une fiche patient'),
(13, 'PATIENT_ARCHIVE', 'Archiver une fiche patient'),
(20, 'AGENDA_MANAGE', 'Gérer les RDV et la file d''attente'),
(30, 'CLINICAL_READ', 'Accéder au dossier médical et observations'),
(31, 'CLINICAL_WRITE', 'Créer consultations, ordonnances et certificats'),
(40, 'BILLING_READ', 'Consulter les factures et la situation financière'),
(41, 'BILLING_WRITE', 'Émettre des factures et encaisser des paiements'),
(50, 'EXPENSE_MANAGE', 'Saisir les charges du cabinet'),
(51, 'FINANCIAL_REPORT_READ', 'Consulter les recettes, charges et indicateurs financiers')
ON DUPLICATE KEY UPDATE libelle=VALUES(libelle);

-- 4. Attribution des privilèges (Matrice stricte)
DELETE FROM role_privileges;

-- ADMIN (Id: 1) : Technique uniquement, aucun accès clinique ni patient
INSERT INTO role_privileges (id_role, id_privilege) VALUES
(1, 1), (1, 2), (1, 3), (1, 4);

-- SECRETAIRE (Id: 3) : Accueil, patients administratifs, agenda, facturation
INSERT INTO role_privileges (id_role, id_privilege) VALUES
(3, 1), (3, 2), (3, 10), (3, 11), (3, 12), (3, 13), (3, 20), (3, 40), (3, 41);

-- MEDECIN (Id: 2) : Clinique + Généralise la secrétaire (RG-02) + Charges
INSERT INTO role_privileges (id_role, id_privilege) VALUES
(2, 1), (2, 2), (2, 10), (2, 11), (2, 12), (2, 13), (2, 20), (2, 30), (2, 31), (2, 40), (2, 41), (2, 50), (2, 51);

-- 5. Utilisateurs de démonstration (Mots de passe hashés BCrypt coût 10)
-- Comptes fictifs ; identifiants publiés dans README.md, jamais stockés en clair ici.
INSERT INTO utilisateurs (id_utilisateur, nom, prenom, email, cin, tel, sexe, login, mot_de_passe_hash, actif)
VALUES
(1, 'El Midaoui', 'Omar', 'admin.omar@yousmile.ma', 'ADMIN001', '0600000001', 'HOMME', 'admin.omar', '$2a$10$0/hyu1W9iF68gLrkwd4//uzF7J8xOgbklfjNLnY7ajG41vbA.Q01y', TRUE),
(2, 'Amine', 'Karim', 'dr.amine@yousmile.ma', 'MED001', '0600000002', 'HOMME', 'dr.amine', '$2a$10$GAKoXkOb.13cAw8NrlwTauahMDR4AmTOBzFS6VT.mMMghaygFMEPC', TRUE),
(3, 'Amina', 'Chraibi', 'amina@yousmile.ma', 'SEC001', '0600000003', 'FEMME', 'amina.secretariat', '$2a$10$VXtRZHMzE1Rrjt2SOOZb/OsYUTncHgJwpswqjebr/0mL2ss476ieS', TRUE)
ON DUPLICATE KEY UPDATE login=VALUES(login);

-- 6. Profils spécifiques
INSERT INTO administrateurs (id_utilisateur, niveau_acces, perimetre_administration, date_nomination)
VALUES (1, 'SUPER_ADMIN', 'Gestion complète système DentalSoft', '2026-01-01')
ON DUPLICATE KEY UPDATE niveau_acces=VALUES(niveau_acces);

INSERT INTO staff (id_utilisateur, salaire, prime, date_recrutement, solde_conge, matricule, fonction)
VALUES 
(2, 20000.00, 3000.00, '2022-01-15', 24, 'STF-0002', 'Chirurgien-Dentiste'),
(3, 7000.00, 800.00, '2023-04-01', 18, 'STF-0003', 'Secrétaire Médicale')
ON DUPLICATE KEY UPDATE fonction=VALUES(fonction);

INSERT INTO medecins (id_utilisateur, specialite, numero_ordre, grade)
VALUES (2, 'Omnipratique & Chirurgie', 'ORD-2022-99', 'Principal')
ON DUPLICATE KEY UPDATE specialite=VALUES(specialite);

INSERT INTO secretaires (id_utilisateur, poste, niveau_etude, langues)
VALUES (3, 'Accueil et facturation', 'Bac+2', 'Arabe, Français, Anglais')
ON DUPLICATE KEY UPDATE poste=VALUES(poste);

-- 7. Attribution des rôles
DELETE FROM utilisateur_roles;
INSERT INTO utilisateur_roles (id_utilisateur, id_role) VALUES
(1, 1),
(2, 2),
(3, 3);

-- 8. Catalogue d'actes initial (pour tester M4 & M6)
INSERT INTO actes (id_acte, libelle, categorie, prix_base, actif) VALUES
(1, 'Consultation standard & Diagnostic', 'Consultation', 200.00, TRUE),
(2, 'Détartrage et polissage', 'Prévention', 400.00, TRUE),
(3, 'Extraction dentaire simple', 'Chirurgie', 450.00, TRUE),
(4, 'Traitement de carie composite', 'Soins', 500.00, TRUE)
ON DUPLICATE KEY UPDATE libelle=VALUES(libelle);

-- 9. Référentiels initiaux d'antécédents et de médicaments (sans dossier patient de démonstration)
INSERT INTO antecedents (code, type, libelle, description, priorite, actif) VALUES
('ALLERGIE_PENICILLINE', 'ALLERGIE', 'Allergie à la pénicilline', 'À confirmer et documenter par le médecin.', 'ELEVEE', TRUE),
('ALLERGIE_LATEX', 'ALLERGIE', 'Allergie au latex', 'À confirmer et documenter par le médecin.', 'ELEVEE', TRUE),
('HYPERTENSION', 'MALADIE_CHRONIQUE', 'Hypertension artérielle', 'Antécédent médical à prendre en compte lors de la consultation.', 'MOYENNE', TRUE),
('DIABETE', 'MALADIE_CHRONIQUE', 'Diabète', 'Antécédent médical à prendre en compte lors de la consultation.', 'MOYENNE', TRUE),
('ANTICOAGULANT', 'TRAITEMENT_EN_COURS', 'Traitement anticoagulant', 'Traitement à vérifier et documenter par le médecin.', 'ELEVEE', TRUE)
ON DUPLICATE KEY UPDATE type=VALUES(type), libelle=VALUES(libelle), description=VALUES(description), priorite=VALUES(priorite), actif=VALUES(actif);

INSERT INTO medicaments (id_medicament, nom, forme, actif) VALUES
(1, 'Paracétamol', 'Comprimé', TRUE),
(2, 'Ibuprofène', 'Comprimé', TRUE),
(3, 'Amoxicilline', 'Gélule', TRUE),
(4, 'Chlorhexidine', 'Solution buccale', TRUE)
ON DUPLICATE KEY UPDATE nom=VALUES(nom), forme=VALUES(forme), actif=VALUES(actif);
