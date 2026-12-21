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
(50, 'EXPENSE_MANAGE', 'Saisir les charges du cabinet')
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
(2, 1), (2, 2), (2, 10), (2, 11), (2, 12), (2, 13), (2, 20), (2, 30), (2, 31), (2, 40), (2, 41), (2, 50);

-- 5. Utilisateurs de démonstration (Mots de passe hashés BCrypt coût 10)
-- admin.omar         / Admin@2025
-- dr.amine           / Medecin@2025
-- amina.secretariat  / Secretariat@2025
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

-- 8. Catalogue clinique de base pour le dossier médical
INSERT INTO antecedents (code, type, libelle, description, priorite, actif) VALUES
('ALLERGIE_PENICILLINE', 'ALLERGIE', 'Allergie à la pénicilline', 'Réaction allergique connue à la pénicilline ou à ses dérivés.', 'ELEVEE', TRUE),
('DIABETE', 'MALADIE_CHRONIQUE', 'Diabète', 'Diabète déclaré par le patient.', 'MOYENNE', TRUE),
('ANTICOAGULANT', 'TRAITEMENT_EN_COURS', 'Traitement anticoagulant', 'Traitement anticoagulant actuellement suivi.', 'ELEVEE', TRUE),
('ALLERGIE_LATEX', 'ALLERGIE', 'Allergie au latex', 'Réaction allergique connue au latex.', 'ELEVEE', TRUE)
ON DUPLICATE KEY UPDATE libelle=VALUES(libelle), description=VALUES(description), priorite=VALUES(priorite);

-- 9. Catalogue d'actes initial (pour tester M4 & M6)
INSERT INTO actes (id_acte, libelle, categorie, prix_base, actif) VALUES
(1, 'Consultation standard & Diagnostic', 'Consultation', 200.00, TRUE),
(2, 'Détartrage et polissage', 'Prévention', 400.00, TRUE),
(3, 'Extraction dentaire simple', 'Chirurgie', 450.00, TRUE),
(4, 'Traitement de carie composite', 'Soins', 500.00, TRUE)
ON DUPLICATE KEY UPDATE libelle=VALUES(libelle);

-- 10. Patients de démonstration (données fictives, identifiants stables)
INSERT INTO patients (id_patient, nom, prenom, date_naissance, sexe, cin, telephone, email, adresse, profession, groupe_sanguin, mutuelle, contact_urgence_nom, contact_urgence_telephone, archive) VALUES
(9001, 'El Amrani', 'Sara', '1992-04-18', 'FEMME', 'TEST9001', '0611009001', 'sara.elamrani@example.test', 'Maarif, Casablanca', 'Enseignante', 'A_POSITIF', 'Mutuelle Démo', 'Nadia El Amrani', '0611009011', FALSE),
(9002, 'Bennani', 'Youssef', '1985-11-03', 'HOMME', 'TEST9002', '0611009002', 'youssef.bennani@example.test', 'Agdal, Rabat', 'Commerçant', 'O_POSITIF', NULL, 'Karim Bennani', '0611009022', FALSE),
(9003, 'Alaoui', 'Meryem', '2001-07-25', 'FEMME', 'TEST9003', '0611009003', 'meryem.alaoui@example.test', 'Bourgogne, Casablanca', 'Étudiante', 'INCONNU', NULL, 'Imane Alaoui', '0611009033', FALSE)
ON DUPLICATE KEY UPDATE nom=VALUES(nom), prenom=VALUES(prenom), telephone=VALUES(telephone), archive=VALUES(archive);

-- Dossiers liés au médecin de démonstration (dr.amine, id_utilisateur=2)
INSERT INTO dossiers_medicaux (id_dossier, numero_dossier, id_patient, id_medecin_createur) VALUES
(9001, 'DEMO-9001', 9001, 2),
(9002, 'DEMO-9002', 9002, 2),
(9003, 'DEMO-9003', 9003, 2)
ON DUPLICATE KEY UPDATE numero_dossier=VALUES(numero_dossier), id_medecin_createur=VALUES(id_medecin_createur);

-- Rendez-vous autour de la date actuelle (à ajuster si vous relancez le seed plus tard)
INSERT INTO rdv (id_rdv, id_dossier, id_medecin, debut, fin, motif, statut) VALUES
(9001, 9001, 2, '2026-12-21 09:00:00', '2026-12-21 09:30:00', 'Contrôle et détartrage', 'TERMINE'),
(9002, 9002, 2, '2026-12-22 10:00:00', '2026-12-22 10:30:00', 'Douleur dentaire', 'CONFIRME'),
(9003, 9003, 2, '2026-12-22 11:00:00', '2026-12-22 11:30:00', 'Consultation initiale', 'PLANIFIE')
ON DUPLICATE KEY UPDATE id_dossier=VALUES(id_dossier), debut=VALUES(debut), fin=VALUES(fin), motif=VALUES(motif), statut=VALUES(statut);
