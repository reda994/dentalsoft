# DentalSoft V1.0 - Cabinet Dentaire YOU SMILE

Application de bureau Java pour la gestion intégrale d'un cabinet dentaire.
Développée dans le cadre du module Java Avancée (EMSI Rabat).

## Stack Technique
- **Langage :** Java 27
- **IHM :** Java Swing
- **Persistance :** JDBC natif (MySQL 8+)
- **Build :** Maven
- **Sécurité :** jBCrypt (coût >= 10)
- **Modélisation :** Lombok, Records Java 27

## Comptes de Démonstration (seed.sql)
- **Administrateur :** `admin.omar` / `Admin@2025`
- **Médecin :** `dr.amine` / `Medecin@2025`
- **Secrétaire :** `amina.secretariat` / `Secretariat@2025`

## Démarrage rapide
1. Exécuter `src/main/resources/schema.sql` puis `src/main/resources/seed.sql` dans MySQL.
2. Vérifier les identifiants MySQL dans `src/main/resources/application.properties`.
3. Lancer la classe principale `ma.dentalsoft.DentalSoftApplication`.
