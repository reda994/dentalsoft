# DentalSoft

Application de bureau Java Swing de gestion d'un cabinet dentaire. La persistance utilise JDBC et MySQL 8+.

## Prérequis

- JDK 27
- Maven 3.9+
- MySQL Server 8.0+
- MySQL Connector/J 8.0.33 (déclaré dans `pom.xml`)

## Configuration locale

Copiez `src/main/resources/application.properties` vers `application.properties` à la racine du dépôt et renseignez les paramètres JDBC de votre poste. Le fichier racine est ignoré par Git. Ne committez jamais un mot de passe ou un autre secret réel.

La configuration du dépôt contient uniquement des valeurs d'exemple. La configuration externe est copiée à côté du JAR lors de `mvn package`.

## Base de données

Exécutez `src/main/resources/schema.sql`, puis `src/main/resources/seed.sql` dans MySQL. Le seed crée les rôles, privilèges et comptes de démonstration.

## Construire et lancer

```shell
mvn clean package
java -jar target/DentalSoft-1.0-SNAPSHOT.jar
```

La classe principale est `ma.dentalsoft.App`. Comptes fictifs créés par le seed : `admin.omar` / `Admin@2025`, `dr.amine` / `Medecin@2025`, `amina.secretariat` / `Secretariat@2025`. Ces mots de passe de démonstration sont publiés ici uniquement ; changez-les avant tout déploiement réel.

## Scénario de démonstration M1

Connectez-vous avec chaque compte pour vérifier la matrice : l’administrateur gère les comptes et les paramètres du cabinet sans accès patient ni clinique ; la secrétaire n’accède pas aux données cliniques ; le médecin a les droits cliniques, les fonctions de caisse, la saisie des charges et les indicateurs financiers. Les comptes doivent être actifs et les mots de passe sont stockés sous forme de hash BCrypt.

Les rôles non administratifs se cumulent. Si un compte possède le rôle `ADMIN`, il reste limité aux privilèges d’authentification, de profil, d’administration des comptes et de gestion du cabinet, même s’il possède aussi un rôle métier.
