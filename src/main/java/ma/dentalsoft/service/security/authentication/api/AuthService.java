package ma.dentalsoft.service.security.authentication.api;


import ma.dentalsoft.dto.security.authentication.*;

public interface AuthService {

    /**
     * Vérifie les identifiants fournis et crée le principal de l'utilisateur.
     *
     * @param request identifiants saisis dans le formulaire de connexion
     * @return résultat contenant soit le principal authentifié, soit les erreurs
     */
    AuthResult authenticate(AuthRequest request);

    /** Termine la session courante et supprime son principal de la mémoire. */
    void logout();

    /** Retourne le principal courant, ou {@code null} hors session. */
    UserPrincipal getCurrentPrincipal();

    /** Charge les informations personnelles complètes de l'utilisateur connecté. */
    UserProfileDto getCurrentProfile();

    /** Met à jour les informations personnelles sans modifier les droits ni le mot de passe. */
    UserProfileDto updateCurrentProfile(UserProfileUpdateRequest request);

    /** Vérifie l'ancien mot de passe puis stocke le nouveau hash BCrypt. */
    void changePassword(PasswordChangeRequest request);
}
