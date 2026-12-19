# DentalSoft — Diagnostic et plan de correction M5 / intégration

> **ERRATUM / statut :** ce plan a été écrit avant correction et contient un constat erroné sur le snapshot. `OrdonnanceRepoImpl.addPrescription` copie `m.nom` directement ; voir le rapport final et `DentalSoft_SQL_Migration_Report.md` pour la conclusion vérifiée. Le plan ne décrit pas toutes les modifications finalement réalisées.

Date : 19 décembre 2026  
Branche vérifiée : `develop`  
État Git observé : un fichier non suivi `DentalSoft_Integration_Audit_Report.md` était déjà présent au début de cette tâche ; il n’a pas été modifié. Aucun changement de code source n’a été fait. Aucun accès à MySQL n’a été tenté.

## Synthèse

M4 et M5 sont **présents dans les sources**, mais ne sont pas intégrés au démarrage standard `App → ApplicationContext → LoginController → MainWorkspaceFrame`. Le module clinique M4 possède un lanceur séparé (`ClinicalLauncher`) qui construit `ClinicalModule`; le tableau de bord l’ouvre par son propre chemin. M5 n’est pas assemblé dans `ApplicationContext` ni dans `ClinicalModule` d’après les sources inspectées : ses contrôleurs, vues, services et repositories existent, mais aucune route depuis le dashboard/point d’entrée vers ces vues n’a été trouvée. Les tests runtime restent donc nécessaires après corrections.

Deux problèmes bloquants sont établis : (1) `pom.xml` demande JDK 27, tandis que Maven 3.9.16 est lancé sur Temurin JDK 21.0.11 ; les exécutables `java`/`javac` ne sont pas directement trouvés dans ce shell. (2) Le schéma SQL ne concorde pas avec les requêtes médicament/prescription : `principe_actif` et `nom_medicament_snapshot` sont utilisés par les repositories, mais absents de `schema.sql`. Une base créée uniquement avec ce schéma ne peut pas satisfaire ces requêtes.

## 1. Java et Maven

### F-01 — Version de compilation imposée à JDK 27

- **Fichier exact :** `pom.xml`
- **Classes/méthodes :** configuration Maven (propriétés `java.version`; `maven-compiler-plugin`; `maven-enforcer-plugin`, exécution `verifier-jdk-27`).
- **Cause racine :** `java.version` vaut `27`, ce qui alimente simultanément `source`, `target` et `release`. Enforcer exige `[27,28)`. Le projet ne peut donc pas compiler sous le JDK effectivement utilisé par Maven.
- **Preuve :** `mvn -version` indique Maven 3.9.16 et Java 21.0.11, Eclipse Adoptium, runtime `C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot`. `java` et `javac` ne sont pas résolus par PowerShell sur `PATH`. La tentative antérieure `mvn test` s’est arrêtée sur Enforcer « JDK 27 » avant compilation.
- **Alignement requis avant toute édition :** choisir une seule cible Java et la rendre cohérente entre documentation, CI, Maven compiler (`release`) et Enforcer. Le contexte du projet indique Java 17+, tandis que le code observé utilise notamment records/text blocks et APIs disponibles en Java 17 ; aucune raison technique au JDK 27 n’a été trouvée dans le pom ou les sources. La voie compatible avec le runtime local est Java 21 (ou Java 17 si la politique de déploiement impose 17, avec compilation `--release 17` et tests sous JDK 17). Ne pas supprimer Enforcer sans cible clairement décidée.
- **Correction proposée :** décider officiellement Java 17 ou 21 ; remplacer la propriété Java unique puis faire référencer Enforcer à la même valeur/version range ; documenter cette cible et fixer CI/IDE au même JDK. S’assurer que `JAVA_HOME`, `PATH`, l’IDE et Maven utilisent la même installation.
- **Test nécessaire :** `mvn -version`, `mvn test`, `mvn package` sur la cible décidée ; confirmer `java -version`/`javac -version` et vérifier le `release` effectif.

## 2. ApplicationContext et accessibilité M4/M5

### F-02 — M4 construit hors contexte commun, mais lancé par dashboard

- **Fichiers exacts :** `src/main/java/ma/dentalsoft/App.java`; `config/ApplicationContext.java`; `ui/modules/authentication/controller/impl/LoginControllerImpl.java`; `ui/modules/dashboard/view/MainWorkspaceFrame.java`; `ui/modules/clinical/ClinicalLauncher.java`; `service/clinical/ClinicalModule.java`.
- **Classes/méthodes :** `App.main`, `ApplicationContext()` / `isReady` / `getBean`, `LoginControllerImpl.onLoginSuccess`, action clinique de `MainWorkspaceFrame`, `ClinicalLauncher.open`, `ClinicalModule(Connection)`.
- **Cause racine :** M4 n’est pas un ensemble de beans `ApplicationContext`. Il est créé à la demande par `ClinicalLauncher` via `ClinicalModule`, qui construit repositories consultation/acte/intervention, `ConsultationService`, `ValidatedConsultationLookup` et `InterventionService` à partir de la connexion. Le dashboard appelle cette voie d’après le code, donc M4 est accessible via ce chemin séparé, sous réserve du privilège et du fonctionnement DB.
- **Preuve :** `App.main` affiche le login par le `LoginController` du contexte. Le login ouvre `MainWorkspaceFrame`. Le tableau de bord contient un chemin `ClinicalLauncher.open(...)`. `ClinicalModule` relie `ConsultationRepoImpl` à `ConsultationServiceImpl` et passe ce dernier à `ValidatedConsultationLookup`.
- **Correction proposée :** garder le pattern de module existant, mais clarifier l’assemblage : soit enregistrer `ClinicalModule` dans `ApplicationContext`, soit conserver le launcher et lui faire réutiliser les services/transaction manager partagés, plutôt que recréer patient/agenda repositories/services. Ajouter un test de composition prouvant que l’action du dashboard construit et ouvre le module avec la session correcte.
- **Test nécessaire :** login médecin autorisé → clic module clinique → consultation listée ; utilisateur sans privilège → accès refusé ; vérifier qu’une seule connexion partagée est utilisée.

### F-03 — Aucun assemblage/chemin UI de M5 trouvé

- **Fichiers exacts :** `config/ApplicationContext.java`; `service/clinical/ClinicalModule.java`; `ui/modules/ordonnances/controller/impl/OrdonnanceControllerImpl.java`; `ui/modules/certificats/controller/impl/CertificatControllerImpl.java`; `ui/modules/medicaments/controller/impl/MedicamentControllerImpl.java`; vues respectives sous `ui/modules/{ordonnances,certificats,medicaments}/view`.
- **Classes/méthodes :** `ApplicationContext()`; `ClinicalModule(Connection)`; constructeurs des contrôleurs et vues M5.
- **Cause racine :** aucun enregistrement/instanciation des `MedicamentRepo`, `OrdonnanceRepo`, `CertificatRepo`, services M5 et contrôleurs M5 n’est présent dans le contexte commun ou `ClinicalModule`. Aucune ouverture des vues M5 n’a été trouvée dans le dashboard/flux clinique inspecté. `ValidatedConsultationLookup` existe mais n’est injecté qu’au M4; aucune injection observée vers `OrdonnanceServiceImpl` / `CertificatServiceImpl`.
- **Preuve :** les références de `ApplicationContext` créent Agenda, Patient, sécurité, administration et `GestionFacturation`, sans classes/packages M5. Le constructeur de `ClinicalModule` assemble M4 uniquement. Les vues/contrôleurs M5 existent, ce qui ne constitue pas à lui seul un chemin accessible.
- **Correction proposée :** créer un point de composition M5 utilisant la connexion JDBC et le `ValidatedConsultationLookup` issu de M4 ; construire les repositories, services et contrôleurs M5 ; exposer les vues dans le parcours dashboard/clinique, protégées par le rôle et privilèges. Réutiliser le pattern Swing existant et éviter une nouvelle architecture.
- **Test nécessaire :** ouvrir chaque vue médicaments/ordonnances/certificats depuis l’application authentifiée ; vérifier l’injection des beans et qu’une consultation validée apparaît comme source admissible ; consultation brouillon/refusée rejetée.

## 3. Règles fonctionnelles M5

### F-04 — Quantité/durée/fréquence contrôlées seulement à l’émission

- **Fichiers exacts :** `service/ordonnances/impl/OrdonnanceServiceImpl.java`; `repository/mySql/ordonnances/OrdonnanceRepoImpl.java`; `src/main/resources/schema.sql`.
- **Méthodes :** `OrdonnanceServiceImpl.addPrescription`, `emit`; `OrdonnanceRepoImpl.addPrescription`.
- **Cause racine :** `addPrescription` vérifie le statut brouillon et le médicament actif, puis transmet quantité/durée/fréquence. Les contrôles `quantite > 0`, `dureeJours > 0`, fréquence non vide n’apparaissent que dans `emit`. Le formulaire UI impose probablement quantité positive via Spinner, mais l’API/service reste appelable avec valeurs invalides ; la règle est différée. Le schéma n’a pas de contraintes CHECK correspondantes.
- **Preuve :** `addPrescription` construit un `Prescription` et appelle le repository sans vérifier les trois champs. `emit` boucle ensuite et rejette les valeurs invalides. `schema.sql` déclare les colonnes NOT NULL, mais pas `CHECK (quantite > 0)` ni `CHECK (duree_jours > 0)`.
- **Correction proposée :** valider les règles dès `addPrescription`, maintenir une validation défensive à l’émission, et envisager des contraintes SQL `CHECK` cohérentes si MySQL 8+ est la cible confirmée. N’imposer aucune modification directe du schéma installé sans migration contrôlée.
- **Test nécessaire :** tests unitaires service pour zéro/négatif/vide ; tests repository/intégration sur base de test ; insertion invalide refusée avant émission.

### F-05 — Règle médicament actif et désactivation

- **Fichiers exacts :** `service/medicaments/impl/MedicamentServiceImpl.java`; `repository/mySql/medicaments/MedicamentRepoImpl.java`; `service/ordonnances/impl/OrdonnanceServiceImpl.java`.
- **Méthodes :** `deactivate`, `MedicamentRepoImpl.deactivate`, `findActiveMedicaments`, `OrdonnanceServiceImpl.addPrescription`, `emit`.
- **Cause racine :** pas de défaut logique évident dans les chemins lus. La désactivation est un UPDATE logique (`actif=FALSE`), pas une suppression. `addPrescription` filtre les médicaments actifs ; `emit` recontrôle les médicaments actifs avant de figer les noms, couvrant une désactivation entre ajout et émission. Cependant M5 n’est pas câblé/accessible depuis le chemin d’application commun et la base possède une incohérence de colonnes (voir F-08), donc le fonctionnement réel reste bloqué.
- **Preuve :** requête `UPDATE medicaments SET actif = FALSE ...`; vérification `Medicament::actif` avant ajout et avant émission.
- **Correction proposée :** conserver ces contrôles, exposer M5 dans l’application et compléter tests de concurrence/désactivation. Afficher seulement les actifs lors d’une nouvelle prescription, tout en gardant l’historique des éléments déjà émis.
- **Test nécessaire :** créer/désactiver médicament ; tentative d’ajout puis tentative d’émission après désactivation ; ancienne ordonnance émise reste imprimable avec son snapshot.

### F-06 — Ordonnance émise immuable et impression

- **Fichiers exacts :** `service/ordonnances/impl/OrdonnanceServiceImpl.java`; `repository/mySql/ordonnances/OrdonnanceRepoImpl.java`; `ui/modules/ordonnances/view/OrdonnanceView.java`; `ui/view/printing/HtmlPrintEngine.java`.
- **Méthodes :** `requireDraft`, `removePrescription`, `emit`, `preparePrint`; repository `findByIdForUpdate`, `removePrescription`, `markIssued`, `freezePrescriptionNames`; UI `previewAndPrint`.
- **Cause racine :** règles d’immutabilité et de réémission semblent codées : mutations exigent `BROUILLON`, émission transactionnelle et conditionnelle, impression réservée à `EMIS`, snapshot du nom. La vue appelle `preview`/impression depuis un même bouton ; réimpression est le même chemin idempotent de lecture. Aucun test runtime n’a confirmé la cohérence ni le comportement du moteur Swing.
- **Preuve :** `requireDraft` lève si statut autre que brouillon ; `markIssued` update avec `WHERE statut='BROUILLON'`; vue n’active impression que pour `EMIS`; `preparePrint` produit `PrintDocument` sans écriture financière.
- **Correction proposée :** pas de changement fonctionnel a priori ; compléter tests service/repository/UI et conserver un test garantissant que preview/reprint n’appelle aucun service facturation.
- **Test nécessaire :** émettre une ordonnance multi-lignes, tenter ajout/retrait/émission à nouveau, modifier ensuite le médicament, re-imprimer deux fois ; vérifier statut, snapshot et nombre inchangés, zéro écriture facture/paiement.

### F-07 — Motif certificat non requis

- **Fichiers exacts :** `service/certificats/impl/CertificatServiceImpl.java`; `src/main/resources/schema.sql`; `repository/mySql/certificats/CertificatRepoImpl.java`.
- **Méthodes :** `createDraft`, `updateDraft`, `cleanMotif`, repository `createDraft`/`updateDraft`.
- **Cause racine :** `cleanMotif` retourne `null` pour motif `null` ou blanc ; colonne SQL `motif` nullable. Ainsi un certificat sans motif est accepté, contrairement à l’exigence « saisir le motif » si celle-ci est obligatoire.
- **Preuve :** code `if (motif == null || motif.isBlank()) return null;`; `motif VARCHAR(500)` sans `NOT NULL`.
- **Correction proposée :** confirmer règle métier puis rejeter motif blanc dans service (message clair). Si le schéma doit imposer le motif, faire une migration future contrôlée après analyse des données historiques ; ne pas altérer la base directement.
- **Test nécessaire :** création/modification avec `null`, blanc, motif valide et longueur 501 ; attendu rejet des deux premiers et du dernier si champ requis/limité.

### F-08 — Incohérence de colonnes médicament et prescription

- **Fichiers exacts :** `src/main/resources/schema.sql`; `repository/mySql/medicaments/MedicamentRepoImpl.java`; `repository/mySql/ordonnances/OrdonnanceRepoImpl.java`.
- **Classes/méthodes :** `MedicamentRepoImpl.findAll`, `save`, `update`, `map`; `OrdonnanceRepoImpl.findPrescriptions`, `addPrescription`, `freezePrescriptionNames`, `mapPrescription`.
- **Cause racine :** la version actuelle de `schema.sql` définit `medicaments(id_medicament, nom, forme, actif)` et omet `principe_actif`. Le repository sélectionne/insère/met à jour cette colonne. Le schéma déclare `prescriptions.nom_medicament_snapshot VARCHAR(200) NOT NULL`, tandis que l’insertion en brouillon passe un snapshot initial `null`, et `freezePrescriptionNames` ne le remplit qu’à l’émission. Cette insertion viole `NOT NULL` avant que l’émission ait lieu. `findPrescriptions` lit aussi ce snapshot.
- **Preuve :** colonnes table directement comparées aux requêtes JDBC : `SELECT ... principe_actif`; `INSERT ... principe_actif`; INSERT prescription avec paramètre snapshot null ; schema indique `NOT NULL`.
- **Correction proposée :** harmoniser une migration SQL versionnée avec le modèle métier choisi : ajouter `principe_actif` (nullable ou obligatoire selon règle validée) et permettre un snapshot NULL uniquement en brouillon, ou mieux figer le nom dès l’insertion. Pour préserver le snapshot historique, assurer qu’il est renseigné au plus tard lors de l’ajout/émission et ne dépend pas du nom courant du médicament. En parallèle, faire concorder les requêtes/repository avec cette décision. Aucune modification de `schema.sql` ou base installée sans validation de migration.
- **Test nécessaire :** appliquer le script de création sur une base jetable dédiée ; CRUD médicament ; créer brouillon ordonnance et ajouter une ligne (doit réussir) ; émettre ; désactiver/renommer le médicament ; relire/réimprimer le snapshot ; s’assurer qu’un schéma manquant échoue avec message de migration clair.

### F-09 — Certificat : dates inclusives et impression

- **Fichiers exacts :** `service/certificats/impl/CertificatServiceImpl.java`; `ui/modules/certificats/view/CertificatView.java`; `ui/view/printing/HtmlPrintEngine.java`.
- **Méthodes :** `validatePeriod`, `preparePrint`, `previewAndPrint` ou action équivalente dans la vue.
- **Cause racine :** la validation autorise dates égales et rejette fin avant début ; durée calculée avec `ChronoUnit.DAYS.between + 1`, soit inclusive. `preparePrint` exige `EMIS` et la vue utilise le moteur HTML. Les règles vues semblent conformes, mais aucun test de rendu/impression/reprint n’a été effectué.
- **Preuve :** code de `validatePeriod`, calcul `+ 1`, condition de statut `EMIS`, génération de `PrintDocument`.
- **Correction proposée :** pas de correction logique démontrée ; ajouter tests jour unique, période multi-jours, dates inversées, échappement HTML, aperçu et réimpression sans mutation.
- **Test nécessaire :** un jour donne 1 ; période du 10 au 12 donne 3 ; date_fin avant date_debut rejetée ; émission puis deux aperçus/impressions laissent certificat et tables facture/paiement inchangés.

## 4. Base et SQL M5

### F-10 — Dérive possible des scripts de schéma/facturation

- **Fichiers exacts :** `src/main/resources/schema.sql`; `src/main/resources/facturation.sql`; `repository/mySql/medicaments/MedicamentRepoImpl.java`; `repository/mySql/ordonnances/OrdonnanceRepoImpl.java`; `repository/mySql/certificats/CertificatRepoImpl.java`.
- **Classes/méthodes :** repositories indiqués plus haut ; scripts `CREATE TABLE` médicaments, prescriptions, certificats.
- **Cause racine :** le schéma principal contient médicaments/ordonnances/prescriptions/certificats et factures/paiements, alors qu’un script séparé existe pour `lignes_facture`. Les divergences avérées sont les colonnes citées dans F-08. Les requêtes certificat joignent `consultations → dossiers_medicaux → patients` et `consultations.id_medecin → medecins → utilisateurs`, relations présentes dans le schéma lu, sans divergence évidente décelée.
- **Preuve :** comparaison statique colonnes SQL/repository ; aucun serveur MySQL ni schéma installé n’a été inspecté.
- **Correction proposée :** choisir un mécanisme canonique de création/migration versionnée ; vérifier chaque requête against un schéma jetable construit depuis ces migrations, pas contre une base utilisateur non identifiée.
- **Test nécessaire :** migration complète sur base de test vide dédiée, puis test JDBC pour toutes les requêtes CRUD M5 et jointures d’impression.

## 5. Plan d’exécution proposé après approbation

1. Confirmer la cible Java (17 ou 21) et aligner Maven/Enforcer/IDE/CI.
2. Sur la cible choisie, exécuter compilation et tests unitaires existants avant toute correction de source.
3. Ajouter des tests unitaires ciblés de règles M5 ; corriger les failles de validation confirmées.
4. Harmoniser le schéma et repositories au moyen d’une migration SQL versionnée, uniquement après validation de la forme du snapshot et du caractère obligatoire de `principe_actif`/motif.
5. Assembler M5 au parcours du dashboard via le modèle M4 existant, session et `ValidatedConsultationLookup` partagés.
6. Lancer tests d’intégration seulement sur une base explicitement jetable/test ; ne pas réutiliser la valeur `dentalsoft_db` tant que son identité n’est pas prouvée.
7. Vérifier manuellement UI, preview/print/reprint et absence d’écritures financières secondaires.

## Conclusion

Le diagnostic révèle des défauts précis, pas seulement des tests manquants : cible JDK non alignée, M5 non accessible depuis le parcours applicatif identifié, mismatch de schéma/repository et snapshot de prescription `NOT NULL` inséré à `NULL`. D’autres règles (médicament actif, immutabilité après émission, dates inclusives) paraissent correctement protégées au niveau service, mais restent à prouver par tests.

Ce fichier est un **plan de diagnostic/correction uniquement**. Aucun code, schéma ou donnée n’a été modifié. La base de données n’a pas été contactée.
