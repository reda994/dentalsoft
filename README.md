# DentalSoft

Application de bureau Java Swing de gestion d'un cabinet dentaire. La persistance utilise JDBC et MySQL 8+.

## Prérequis

- JDK 21
- Maven
- MySQL 8+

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

La classe principale est `ma.dentalsoft.App`. Les identifiants de démonstration figurent en commentaires dans `seed.sql`; changez-les avant tout déploiement réel.
