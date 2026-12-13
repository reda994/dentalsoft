package ma.dentalsoft.repository.api.security;


import ma.dentalsoft.domain.users.Utilisateur;
import ma.dentalsoft.repository.api.CrudRepo;
import java.util.Map;

public interface UserRepo extends CrudRepo<Utilisateur, Long>
{
        Utilisateur findByLogin(String login);

        /**
         * @deprecated utiliser findByLogin puis PasswordEncoder.matches dans le service.
         */
        @Deprecated
        Utilisateur findByLoginAndPassword(String login, String encodedPassword);

        int countActiveAdministratorsForUpdate();
        void synchronizeProfessionalProfile(Utilisateur utilisateur);
        Map<String, String> findProfessionalFields(Long userId);

}
