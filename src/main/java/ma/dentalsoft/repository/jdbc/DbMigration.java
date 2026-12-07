package ma.dentalsoft.repository.jdbc;

import java.sql.Connection;
import java.sql.Statement;

public final class DbMigration {
    private DbMigration() {}

    public static synchronized void migrate(Connection conn) {
        try (Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS staff (
                    id_utilisateur BIGINT PRIMARY KEY,
                    salaire DOUBLE DEFAULT 0,
                    prime DOUBLE DEFAULT 0,
                    date_recrutement DATE,
                    solde_conge INT DEFAULT 30,
                    matricule VARCHAR(50),
                    fonction VARCHAR(100),
                    staff_actif BOOLEAN DEFAULT TRUE,
                    CONSTRAINT fk_staff_usr FOREIGN KEY (id_utilisateur) REFERENCES utilisateurs(id_utilisateur) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS medecins (
                    id_utilisateur BIGINT PRIMARY KEY,
                    specialite VARCHAR(100) DEFAULT 'Dentisterie générale',
                    numero_ordre VARCHAR(50) DEFAULT 'ORDRE-1234',
                    grade_medecin VARCHAR(50) DEFAULT 'Praticien Spécialiste',
                    CONSTRAINT fk_med_usr FOREIGN KEY (id_utilisateur) REFERENCES staff(id_utilisateur) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS secretaires (
                    id_utilisateur BIGINT PRIMARY KEY,
                    poste_secretaire VARCHAR(100) DEFAULT 'Accueil & Facturation',
                    niveau_etude VARCHAR(100) DEFAULT 'Bac+2 Gestion',
                    langues VARCHAR(255) DEFAULT 'Français, Arabe, Anglais',
                    CONSTRAINT fk_sec_usr FOREIGN KEY (id_utilisateur) REFERENCES staff(id_utilisateur) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS administrateurs (
                    id_utilisateur BIGINT PRIMARY KEY,
                    niveau_acces VARCHAR(50) DEFAULT 'SUPER_ADMIN',
                    perimetre_administration VARCHAR(100) DEFAULT 'GLOBAL',
                    date_nomination DATE,
                    CONSTRAINT fk_adm_usr FOREIGN KEY (id_utilisateur) REFERENCES utilisateurs(id_utilisateur) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            """);

            // Migration des données démo pour peupler les tables filles
            st.execute("""
                INSERT IGNORE INTO administrateurs (id_utilisateur, niveau_acces, perimetre_administration, date_nomination)
                SELECT id_utilisateur, 'SUPER_ADMIN', 'CABINET_TOTAL', CURDATE()
                FROM utilisateurs WHERE login = 'admin.omar';
            """);

            st.execute("""
                INSERT IGNORE INTO staff (id_utilisateur, salaire, prime, date_recrutement, solde_conge, matricule, fonction, staff_actif)
                SELECT id_utilisateur, 22000.0, 3000.0, '2020-01-15', 30, 'MED-001', 'Médecin Dentiste', TRUE
                FROM utilisateurs WHERE login = 'dr.amine';
            """);
            st.execute("""
                INSERT IGNORE INTO medecins (id_utilisateur, specialite, numero_ordre, grade_medecin)
                SELECT id_utilisateur, 'Chirurgie & Orthodontie', 'ORDRE-MA-984', 'Spécialiste Associé'
                FROM utilisateurs WHERE login = 'dr.amine';
            """);

            st.execute("""
                INSERT IGNORE INTO staff (id_utilisateur, salaire, prime, date_recrutement, solde_conge, matricule, fonction, staff_actif)
                SELECT id_utilisateur, 6500.0, 800.0, '2022-03-01', 25, 'SEC-002', 'Secrétaire Médicale', TRUE
                FROM utilisateurs WHERE login = 'amina.secretariat';
            """);
            st.execute("""
                INSERT IGNORE INTO secretaires (id_utilisateur, poste_secretaire, niveau_etude, langues)
                SELECT id_utilisateur, 'Responsable Accueil et Agenda', 'Bac+3 Secrétariat Médical', 'Français, Arabe'
                FROM utilisateurs WHERE login = 'amina.secretariat';
            """);
        } catch (Exception ignored) {}
    }
}
