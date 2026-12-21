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

Pour une nouvelle base, exécutez `src/main/resources/schema.sql`, puis `src/main/resources/seed.sql`. `schema.sql` crée déjà `lignes_facture`.

Pour une base existante dont `lignes_facture` manque, sauvegardez d’abord la base puis appliquez la migration M6 idempotente depuis PowerShell à la racine du dépôt :

```powershell
mysql -u root -p dentalsoft_db < src/main/resources/db/migration/V2__create_facturation_lines.sql
```

Adaptez `-u root -p` aux identifiants MySQL locaux. La commande ne supprime ni ne modifie les lignes existantes. Elle requiert que `factures` existe déjà. Pour vérifier la table et ses contraintes après migration : `SHOW CREATE TABLE lignes_facture;`.

La migration n’est pas exécutée automatiquement au démarrage de l’application. Pour une base de test dédiée, créer d’abord `dentalsoft_m6_test`, importer `schema.sql` puis `seed.sql` dans cette base et définir `M6_TEST_PORT` sur le port MySQL. Les tests d’intégration écrivent dans cette base dédiée.

## Construire et lancer

```shell
mvn clean package
java -jar target/DentalSoft-1.0-SNAPSHOT.jar
```

La classe principale est `ma.dentalsoft.App`. Les identifiants de démonstration figurent en commentaires dans `seed.sql`; changez-les avant tout déploiement réel.
