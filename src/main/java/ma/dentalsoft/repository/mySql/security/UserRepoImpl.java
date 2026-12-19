package ma.dentalsoft.repository.mySql.security;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ma.dentalsoft.domain.users.*;
import ma.dentalsoft.repository.api.security.RoleRepo;
import ma.dentalsoft.repository.api.security.UserRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.repository.jdbc.RowMappers;
import ma.dentalsoft.shared.RepositoryException;

public class UserRepoImpl implements UserRepo {

    // Requête SELECT calibrée strictement sur la structure de VOTRE table utilisateurs et tables filles
    private static final String SELECT_COLUMNS = """
            u.id_utilisateur, u.nom, u.prenom, u.email, u.adresse, u.cin, u.tel, u.sexe,
            u.login, u.mot_de_passe_hash AS mot_de_passe, u.last_login_date, u.date_naissance, u.avatar,
            u.actif,
            s.salaire, s.prime, s.date_recrutement, s.solde_conge, s.matricule, s.fonction,
            m.specialite, m.numero_ordre, m.grade AS grade_medecin,
            sec.poste AS poste_secretaire, sec.niveau_etude, sec.langues,
            a.niveau_acces, a.perimetre_administration, a.date_nomination,
            COALESCE((SELECT r.type FROM utilisateur_roles ur JOIN roles r ON r.id_role=ur.id_role
                      WHERE ur.id_utilisateur=u.id_utilisateur ORDER BY r.id_role LIMIT 1), 'UTILISATEUR') AS user_kind
            """;

    private static final String USER_FROM = """
            FROM utilisateurs u
            LEFT JOIN staff s ON s.id_utilisateur = u.id_utilisateur
            LEFT JOIN medecins m ON m.id_utilisateur = u.id_utilisateur
            LEFT JOIN secretaires sec ON sec.id_utilisateur = u.id_utilisateur
            LEFT JOIN administrateurs a ON a.id_utilisateur = u.id_utilisateur
            """;

    private final Connection connection;
    private final RoleRepo roleRepo;

    public UserRepoImpl(Connection connection) {
        this.connection = connection;
        this.roleRepo = new RoleRepoImpl(connection);
    }

    @Override
    public List<Utilisateur> findAll() {
        return findUsers("SELECT " + SELECT_COLUMNS + USER_FROM + " ORDER BY u.id_utilisateur");
    }

    @Override
    public Utilisateur findById(Long identity) {
        if (identity == null) return null;
        return findFirstUser(
                "SELECT " + SELECT_COLUMNS + USER_FROM + " WHERE u.id_utilisateur = ?",
                identity
        );
    }

    @Override
    public Utilisateur findByLogin(String login) {
        if (login == null || login.isBlank()) return null;
        return findFirstUser(
                "SELECT " + SELECT_COLUMNS + USER_FROM + " WHERE u.login = ?",
                login.trim()
        );
    }

    @Override
    @Deprecated
    public Utilisateur findByLoginAndPassword(String login, String encodedPassword) {
        if (login == null || encodedPassword == null) return null;
        return findFirstUser("""
                SELECT %s %s
                WHERE u.login = ? AND u.mot_de_passe_hash = ?
                """.formatted(SELECT_COLUMNS, USER_FROM), login.trim(), encodedPassword);
    }

    @Override public int countActiveAdministratorsForUpdate() {
        var sql = "SELECT u.id_utilisateur FROM utilisateurs u JOIN utilisateur_roles ur ON ur.id_utilisateur=u.id_utilisateur JOIN roles r ON r.id_role=ur.id_role WHERE u.actif=TRUE AND r.type='ADMIN' ORDER BY u.id_utilisateur FOR UPDATE";
        try (var statement = connection.prepareStatement(sql); var rows = statement.executeQuery()) {
            int count=0; while(rows.next()) count++; return count;
        } catch (SQLException e) { throw JdbcUtil.dataAccessException("Verrouillage des comptes administrateurs impossible",e); }
    }

    @Override public void synchronizeProfessionalProfile(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null) throw new IllegalArgumentException("Compte enregistré obligatoire");
        syncSpecialization(utilisateur);
    }


    @Override public java.util.Map<String,String> findProfessionalFields(Long userId) {
        var sql="SELECT s.fonction,s.matricule,s.date_recrutement,s.salaire,s.prime,s.solde_conge,m.specialite,m.numero_ordre,m.grade AS grade_medecin,sec.poste AS poste_secretaire,sec.niveau_etude,sec.langues,a.niveau_acces,a.perimetre_administration,a.date_nomination FROM utilisateurs u LEFT JOIN staff s ON s.id_utilisateur=u.id_utilisateur LEFT JOIN medecins m ON m.id_utilisateur=u.id_utilisateur LEFT JOIN secretaires sec ON sec.id_utilisateur=u.id_utilisateur LEFT JOIN administrateurs a ON a.id_utilisateur=u.id_utilisateur WHERE u.id_utilisateur=?";
        try(var statement=connection.prepareStatement(sql)){statement.setLong(1,userId);try(var rows=statement.executeQuery()){if(!rows.next())return java.util.Map.of();var fields=new java.util.LinkedHashMap<String,String>();for(String column:List.of("fonction","matricule","date_recrutement","salaire","prime","solde_conge","specialite","numero_ordre","grade_medecin","poste_secretaire","niveau_etude","langues","niveau_acces","perimetre_administration","date_nomination")){String value=rows.getString(column);if(value!=null)fields.put(column,value);}return java.util.Map.copyOf(fields);}}
        catch(SQLException e){throw JdbcUtil.dataAccessException("Lecture du profil professionnel impossible",e);}
    }

    @Override
    public Utilisateur save(Utilisateur utilisateur) {
        if (utilisateur == null) {
            throw new IllegalArgumentException("L'utilisateur ne peut pas être null");
        }
        var sql = """
                INSERT INTO utilisateurs (
                    nom, prenom, email, adresse, cin, tel, sexe, login,
                    mot_de_passe_hash, last_login_date, date_naissance, avatar, actif
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, true, userParameters(utilisateur));
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout de l'utilisateur", affectedRows);
            if (affectedRows == 0) {
                throw new RepositoryException("Aucun utilisateur n'a été ajouté");
            }
            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant utilisateur");
            }
            utilisateur.setId(generatedKeys.getLong(1));
            syncSpecialization(utilisateur);
            if (utilisateur.getRole() != null && utilisateur.getRole().getId() != null) {
                roleRepo.assignRoleToUser(utilisateur.getId(), utilisateur.getRole().getId());
            }
            return utilisateur;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'ajout de l'utilisateur", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null) return false;
        var sql = """
                UPDATE utilisateurs SET
                    nom = ?, prenom = ?, email = ?, adresse = ?, cin = ?, tel = ?,
                    sexe = ?, login = ?, mot_de_passe_hash = ?, last_login_date = ?,
                    date_naissance = ?, avatar = ?, actif = ?
                WHERE id_utilisateur = ?
                """;
        var parameters = new ArrayList<>(Arrays.asList(userParameters(utilisateur)));
        parameters.add(utilisateur.getId());
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, false, parameters.toArray());
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification de l'utilisateur", affectedRows);
            return affectedRows > 0 || existsById(utilisateur.getId());
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification de l'utilisateur " + utilisateur.getId(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Utilisateur utilisateur) {
        return utilisateur != null && deleteById(utilisateur.getId());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) return false;
        // Soft delete selon vos règles de gestion
        var sql = "UPDATE utilisateurs SET actif = false WHERE id_utilisateur = ?";
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, identity);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Désactivation de l'utilisateur", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression/archivage de l'utilisateur " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private List<Utilisateur> findUsers(String sql, Object... parameters) {
        var utilisateurs = new ArrayList<Utilisateur>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) utilisateurs.add(RowMappers.toUtilisateur(resultSet));
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des utilisateurs", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
        for (var utilisateur : utilisateurs) {
            var roles = roleRepo.findRolesByUtilisateurId(utilisateur.getId());
            utilisateur.setRole(roles.isEmpty() ? null : roles.get(0));
        }
        return utilisateurs;
    }

    private Utilisateur findFirstUser(String sql, Object... parameters) {
        var utilisateurs = findUsers(sql, parameters);
        return utilisateurs.isEmpty() ? null : utilisateurs.get(0);
    }

    private Object[] userParameters(Utilisateur utilisateur) {
        return new Object[]{
                utilisateur.getNom(),
                utilisateur.getPrenom(),
                utilisateur.getEmail(),
                utilisateur.getAdresse(),
                utilisateur.getCin(),
                utilisateur.getTel(),
                utilisateur.getSexe() == null ? null : utilisateur.getSexe().name(),
                utilisateur.getLogin(),
                utilisateur.getMotDePasse(),
                utilisateur.getLastLoginDate(),
                utilisateur.getDateNaissance(),
                utilisateur.getAvatar(),
                utilisateur.getActif() == null || utilisateur.getActif()
        };
    }

    private void syncSpecialization(Utilisateur utilisateur) {
        if (utilisateur instanceof Staff staff) {
            executeSubtypeUpdate("""
                    INSERT INTO staff (id_utilisateur, salaire, prime, date_recrutement,
                        solde_conge, matricule, fonction)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE salaire=VALUES(salaire), prime=VALUES(prime),
                        date_recrutement=VALUES(date_recrutement), solde_conge=VALUES(solde_conge),
                        matricule=VALUES(matricule), fonction=VALUES(fonction)
                    """, utilisateur.getId(), staff.getSalaire(), staff.getPrime(),
                    staff.getDateRecrutement(), staff.getSoldeConge(), staff.getMatricule(),
                    staff.getFonction());
        }
        if (utilisateur instanceof Medecin medecin) {
            executeSubtypeUpdate("""
                    INSERT INTO medecins (id_utilisateur, specialite, numero_ordre, grade)
                    VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE specialite=VALUES(specialite),
                        numero_ordre=VALUES(numero_ordre), grade=VALUES(grade)
                    """, utilisateur.getId(), medecin.getSpecialite(),
                    medecin.getNumeroOrdre(), medecin.getGrade());
        } else if (utilisateur instanceof Secretaire secretaire) {
            executeSubtypeUpdate("""
                    INSERT INTO secretaires (id_utilisateur, poste, niveau_etude, langues)
                    VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE poste=VALUES(poste),
                        niveau_etude=VALUES(niveau_etude), langues=VALUES(langues)
                    """, utilisateur.getId(), secretaire.getPoste(),
                    secretaire.getNiveauEtude(), secretaire.getLangues());
        } else if (utilisateur instanceof Admin admin) {
            executeSubtypeUpdate("""
                    INSERT INTO administrateurs (id_utilisateur, niveau_acces,
                        perimetre_administration, date_nomination)
                    VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE niveau_acces=VALUES(niveau_acces),
                        perimetre_administration=VALUES(perimetre_administration),
                        date_nomination=VALUES(date_nomination)
                    """, utilisateur.getId(), admin.getNiveauAcces(),
                    admin.getPerimetreAdministration(), admin.getDateNomination());
        }
    }

    private void executeSubtypeUpdate(String sql, Object... parameters) {
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw JdbcUtil.dataAccessException("Erreur pendant la synchronisation du profil utilisateur", exception);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private boolean existsById(Long userId) {
        try (var statement = connection.prepareStatement(
                "SELECT 1 FROM utilisateurs WHERE id_utilisateur=?")) {
            statement.setLong(1, userId);
            try (var rows = statement.executeQuery()) { return rows.next(); }
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Vérification du compte utilisateur impossible", e);
        }
    }

}
