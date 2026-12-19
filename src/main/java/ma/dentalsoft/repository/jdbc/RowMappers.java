package ma.dentalsoft.repository.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.domain.enums.Sexe;
import ma.dentalsoft.domain.users.Admin;
import ma.dentalsoft.domain.users.Medecin;
import ma.dentalsoft.domain.users.Role;
import ma.dentalsoft.domain.users.Secretaire;
import ma.dentalsoft.domain.users.Staff;
import ma.dentalsoft.domain.users.Utilisateur;

public final class RowMappers {
    private RowMappers() {}

    public static Role toRole(ResultSet resultSet) throws SQLException {
        long roleId = 0L;
        try { roleId = resultSet.getLong("id_role"); } catch (SQLException e) { roleId = resultSet.getLong("id"); }
        String roleTypeStr = "ADMIN";
        try { roleTypeStr = resultSet.getString("type"); } catch (SQLException e) { roleTypeStr = resultSet.getString("role_type"); }

        return new Role(
                roleId,
                resultSet.getString("libelle"),
                RoleType.valueOf(roleTypeStr),
                new java.util.ArrayList<>()
        );
    }

    public static Utilisateur toUtilisateur(ResultSet resultSet) throws SQLException {
        String kind = null;
        try { kind = resultSet.getString("user_kind"); } catch (SQLException ignored) {}

        Utilisateur utilisateur = switch (kind == null ? "UTILISATEUR" : kind.toUpperCase()) {
            case "MEDECIN" -> new Medecin();
            case "SECRETAIRE" -> new Secretaire();
            case "ADMIN" -> new Admin();
            default -> new Utilisateur();
        };

        long userId = 0L;
        try { userId = resultSet.getLong("id_utilisateur"); } catch (SQLException e) { userId = resultSet.getLong("id"); }
        utilisateur.setId(userId);
        utilisateur.setNom(resultSet.getString("nom"));
        utilisateur.setPrenom(resultSet.getString("prenom"));
        utilisateur.setEmail(resultSet.getString("email"));
        try { utilisateur.setAdresse(resultSet.getString("adresse")); } catch (Exception ignored) {}
        try { utilisateur.setCin(resultSet.getString("cin")); } catch (Exception ignored) {}
        try {
            utilisateur.setTel(resultSet.getString("tel"));
        } catch (SQLException e) {
            try { utilisateur.setTel(resultSet.getString("telephone")); } catch (Exception ignored) {}
        }
        try {
            String sexe = resultSet.getString("sexe");
            if (sexe != null) utilisateur.setSexe(Sexe.valueOf(sexe));
        } catch (Exception ignored) {}

        utilisateur.setLogin(resultSet.getString("login"));
        utilisateur.setMotDePasse(resultSet.getString("mot_de_passe"));
        try { utilisateur.setAvatar(resultSet.getString("avatar")); } catch (Exception ignored) {}
        try { utilisateur.setActif(resultSet.getBoolean("actif")); } catch (SQLException ignored) {}

        try {
            var lastLogin = resultSet.getTimestamp("last_login_date");
            if (lastLogin != null) utilisateur.setLastLoginDate(lastLogin.toLocalDateTime());
        } catch (Exception ignored) {}

        try {
            var naissance = resultSet.getDate("date_naissance");
            if (naissance != null) utilisateur.setDateNaissance(naissance.toLocalDate());
        } catch (Exception ignored) {}

        if (utilisateur instanceof Staff staff) {
            try { staff.setSalaire(resultSet.getBigDecimal("salaire")); } catch (Exception ignored) {}
            try { staff.setPrime(resultSet.getBigDecimal("prime")); } catch (Exception ignored) {}
            try {
                var rec = resultSet.getDate("date_recrutement");
                if (rec != null) staff.setDateRecrutement(rec.toLocalDate());
            } catch (Exception ignored) {}
            try { staff.setSoldeConge(resultSet.getObject("solde_conge", Integer.class)); } catch (Exception ignored) {}
            try { staff.setMatricule(resultSet.getString("matricule")); } catch (Exception ignored) {}
            try { staff.setFonction(resultSet.getString("fonction")); } catch (Exception ignored) {}
            try { staff.setActif(resultSet.getObject("actif", Boolean.class)); } catch (Exception ignored) {}
        }

        if (utilisateur instanceof Medecin medecin) {
            try { medecin.setSpecialite(resultSet.getString("specialite")); } catch (Exception ignored) {}
            try { medecin.setNumeroOrdre(resultSet.getString("numero_ordre")); } catch (Exception ignored) {}
            try { medecin.setGrade(resultSet.getString("grade_medecin")); } catch (Exception ignored) {}
        } else if (utilisateur instanceof Secretaire secretaire) {
            try { secretaire.setPoste(resultSet.getString("poste_secretaire")); } catch (Exception ignored) {}
            try { secretaire.setNiveauEtude(resultSet.getString("niveau_etude")); } catch (Exception ignored) {}
            try { secretaire.setLangues(resultSet.getString("langues")); } catch (Exception ignored) {}
        } else if (utilisateur instanceof Admin admin) {
            try { admin.setNiveauAcces(resultSet.getString("niveau_acces")); } catch (Exception ignored) {}
            try { admin.setPerimetreAdministration(resultSet.getString("perimetre_administration")); } catch (Exception ignored) {}
            try {
                var appointment = resultSet.getDate("date_nomination");
                if (appointment != null) admin.setDateNomination(appointment.toLocalDate());
            } catch (Exception ignored) {}
        }

        return utilisateur;
    }
}
