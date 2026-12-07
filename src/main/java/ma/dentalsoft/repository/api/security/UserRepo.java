package ma.dentalsoft.repository.api.security;


import ma.dentalsoft.domain.users.Utilisateur;
import ma.dentalsoft.repository.api.CrudRepo;

public interface UserRepo extends CrudRepo<Utilisateur, Long>
{
        Utilisateur findByLogin(String login);

        /**
         * @deprecated utiliser findByLogin puis PasswordEncoder.matches dans le service.
         */
        @Deprecated
        Utilisateur findByLoginAndPassword(String login, String encodedPassword);

}
