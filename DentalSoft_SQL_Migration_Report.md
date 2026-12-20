# DentalSoft — Rapport de migration SQL

## Problèmes constatés et correction

1. `medicaments` ne déclarait pas `principe_actif`, colonne lue/écrite par `MedicamentRepoImpl`. Le schéma frais déclare maintenant `principe_actif VARCHAR(200) NOT NULL`.
2. `OrdonnanceRepoImpl.addPrescription` utilise `INSERT ... SELECT ... m.nom`; le snapshot n’est **pas** inséré comme NULL. `nom_medicament_snapshot NOT NULL` est cohérent et demeure inchangé. À l’ajout le nom courant est copié, puis `freezePrescriptionNames` le rafraîchit atomiquement à l’émission ; le document émis garde donc le nom à l’émission et ne dépend plus du nom ultérieur.
3. Les quantités/durées des prescriptions et l’ordre chronologique des certificats sont validés au service et protégés également par des `CHECK` dans le schéma frais.

## Fichier de migration livré

`src/main/resources/db/migration/V1__align_m5_schema.sql`

La migration est additive : ajoute `principe_actif` en nullable pour les lignes médicamenteuses historiques, puis ajoute les contraintes de prescription et de dates. Elle ne modifie ni ne supprime de lignes. Elle ne rend pas les motifs historiques obligatoires et n’invente pas de principe actif. Une future migration pourrait rendre la colonne active non nullable après revue et correction clinique des lignes existantes.

## Ordre d’installation

- **Base neuve :** exécuter le `schema.sql` corrigé. `facturation.sql` reste le script complémentaire pour `lignes_facture` suivant la documentation existante.
- **Base existante :** sauvegarde et identification de l’environnement requises ; appliquer une fois la migration versionnée V1 via le processus contrôlé de l’exploitant. Les contraintes `CHECK` échoueront si des données existantes violent les règles, sans effacer ces données.
- Ne pas exécuter les deux voies de migration sur une base sans mécanisme de suivi/version et inspection préalable.

## Compatibilité, test et état

- Cible MySQL annoncée : 8+. Les contraintes `CHECK` sont effectivement appliquées à partir de MySQL 8.0.16 ; confirmer la version effective avant migration.
- Vérification par comparaison statique des colonnes/query M5 : **PARTIAL** ; les repositories médicament, ordonnance et certificat ont été inspectés, mais pas toutes les requêtes SQL M1–M6 sur une base.
- Test de migration sur base jetable : **BLOCKED**. Aucune base explicitement dédiée n’est configurée ; aucune connexion ni exécution du script n’a eu lieu dans le run final.
- Le test Maven MySQL est désormais exigeant : `-Djdbc.test.url=jdbc:mysql://host/dentalsoft_test` et identifiants `jdbc.test.user`/`jdbc.test.password`; le nom de base doit finir par `_test`.

## Prudence données historiques

La migration n’est pas auto-appliquée par l’application. Elle conserve les valeurs historiques. Ne pas remplir `principe_actif` avec une valeur inventée ; inspecter les médicaments existants et demander au personnel clinique les données exactes avant d’imposer NOT NULL sur une base en place.
