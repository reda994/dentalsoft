package ma.dentalsoft.repository.mySql.security;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.users.Role;
import ma.dentalsoft.repository.api.security.RoleRepo;
import ma.dentalsoft.repository.jdbc.JdbcUtil;
import ma.dentalsoft.repository.jdbc.RowMappers;
import ma.dentalsoft.shared.RepositoryException;

public class RoleRepoImpl implements RoleRepo {

    private static final String SELECT_COLUMNS = "id_role, libelle, type";
    private final Connection connection;

    public RoleRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Role> findAll() {
        return findRoles("SELECT " + SELECT_COLUMNS + " FROM roles ORDER BY id_role");
    }

    @Override
    public Role findById(Long identity) {
        if (identity == null) return null;
        return findFirstRole(
                "SELECT " + SELECT_COLUMNS + " FROM roles WHERE id_role = ?",
                identity
        );
    }

    @Override
    public Role findByLibelle(String libelle) {
        if (libelle == null || libelle.isBlank()) return null;
        return findFirstRole(
                "SELECT " + SELECT_COLUMNS + " FROM roles WHERE libelle = ?",
                libelle.trim()
        );
    }

    @Override
    public Role findByType(RoleType type) {
        if (type == null) return null;
        return findFirstRole(
                "SELECT " + SELECT_COLUMNS + " FROM roles WHERE type = ?",
                type.name()
        );
    }

    @Override
    public Role save(Role role) {
        if (role == null) throw new IllegalArgumentException("Le rôle ne peut pas être null");

        var sql = "INSERT INTO roles (libelle, type) VALUES (?, ?)";
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, true, role.getLibelle(), role.getType().name());
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout du rôle", affectedRows);
            if (affectedRows == 0) throw new RepositoryException("Aucun rôle n'a été ajouté");

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant de rôle");
            }
            role.setId(generatedKeys.getLong(1));
            if (role.getPrivileges() != null) {
                for (var privilege : role.getPrivileges()) addPrivilege(role.getId(), privilege);
            }
            return role;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'ajout du rôle", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Role role) {
        if (role == null || role.getId() == null) return false;
        var sql = "UPDATE roles SET libelle = ?, type = ? WHERE id_role = ?";
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, false, role.getLibelle(), role.getType().name(), role.getId());
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification du rôle", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la modification du rôle " + role.getId(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Role role) {
        return role != null && deleteById(role.getId());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) return false;
        var sql = "DELETE FROM roles WHERE id_role = ?";
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, identity);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression du rôle", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la suppression du rôle " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<String> getPrivileges(Long roleId) {
        var privileges = new ArrayList<String>();
        if (roleId == null) return privileges;
        var sql = """
                SELECT p.code
                FROM privileges p
                JOIN role_privileges rp ON rp.id_privilege = p.id_privilege
                WHERE rp.id_role = ?
                ORDER BY p.code
                """;
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, roleId);
            resultSet = statement.executeQuery();
            while (resultSet.next()) privileges.add(resultSet.getString("code"));
            return privileges;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des privilèges du rôle " + roleId, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<String> getPrivilegeLabels(Long roleId) {
        var labels = new ArrayList<String>();
        if (roleId == null) return labels;
        var sql = """
                SELECT p.libelle
                FROM privileges p
                JOIN role_privileges rp ON rp.id_privilege = p.id_privilege
                WHERE rp.id_role = ?
                ORDER BY p.libelle
                """;
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, roleId);
            resultSet = statement.executeQuery();
            while (resultSet.next()) labels.add(resultSet.getString("libelle"));
            return labels;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des libellés de privilèges", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public void addPrivilege(Long roleId, String privilege) {
        if (roleId == null || privilege == null || privilege.isBlank()) return;
        executeUpdate(
                "INSERT IGNORE INTO privileges (code, libelle) VALUES (?, ?)",
                "Création du privilège", privilege.trim(), privilege.trim());
        executeUpdate("""
                INSERT IGNORE INTO role_privileges (id_role, id_privilege)
                SELECT ?, id_privilege FROM privileges WHERE code = ?
                """, "Attribution du privilège", roleId, privilege.trim());
    }

    @Override
    public void removePrivilege(Long roleId, String privilege) {
        if (roleId == null || privilege == null || privilege.isBlank()) return;
        executeUpdate("""
                DELETE rp FROM role_privileges rp
                JOIN privileges p ON p.id_privilege = rp.id_privilege
                WHERE rp.id_role = ? AND p.code = ?
                """, "Retrait du privilège", roleId, privilege.trim());
    }

    @Override
    public boolean existsByLibelle(String libelle) {
        return findByLibelle(libelle) != null;
    }

    @Override
    public List<Role> findRolesByUtilisateurId(Long utilisateurId) {
        if (utilisateurId == null) return new ArrayList<>();
        return findRoles("""
                SELECT r.id_role, r.libelle, r.type
                FROM roles r
                JOIN utilisateur_roles ur ON ur.id_role = r.id_role
                WHERE ur.id_utilisateur = ?
                ORDER BY r.id_role
                """, utilisateurId);
    }

    @Override
    public void assignRoleToUser(Long utilisateurId, Long roleId) {
        if (utilisateurId == null || roleId == null) return;
        executeUpdate(
                "INSERT IGNORE INTO utilisateur_roles (id_utilisateur, id_role) VALUES (?, ?)",
                "Attribution du rôle", utilisateurId, roleId);
    }

    @Override
    public void removeRoleFromUser(Long utilisateurId, Long roleId) {
        if (utilisateurId == null || roleId == null) return;
        executeUpdate(
                "DELETE FROM utilisateur_roles WHERE id_utilisateur = ? AND id_role = ?",
                "Retrait du rôle", utilisateurId, roleId);
    }

    private Role findFirstRole(String sql, Object... parameters) {
        var roles = findRoles(sql, parameters);
        return roles.isEmpty() ? null : roles.getFirst();
    }

    private List<Role> findRoles(String sql, Object... parameters) {
        var roles = new ArrayList<Role>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) roles.add(RowMappers.toRole(resultSet));
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des rôles", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
        roles.forEach(role -> role.setPrivileges(getPrivileges(role.getId())));
        return roles;
    }

    private int executeUpdate(String sql, String operation, Object... parameters) {
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows(operation, affectedRows);
            return affectedRows;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur JDBC : " + operation, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }
}
