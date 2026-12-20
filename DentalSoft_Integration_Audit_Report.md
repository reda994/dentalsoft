# DentalSoft v1.0 — Rapport d’audit d’intégration

Date d’audit : 19 décembre 2026  
Branche observée : `develop` (`origin/develop`)  
État initial Git : propre (`develop...origin/develop`, aucun fichier modifié)  
Périmètre : inspection statique du dépôt et tentative de lancement des tests Maven. Aucun enregistrement de base n’a été modifié.

## 1. Résumé exécutif

**Verdict : DentalSoft n’est pas démontré comme pleinement intégré ni prêt pour une démonstration fonctionnelle.** Les sources présentent des couches UI, contrôleur, service et repository pour plusieurs modules, mais l’exécution réelle n’a pas été établie : `mvn test` échoue à la règle Enforcer qui exige JDK 27, avant compilation et avant les tests. La base MySQL n’a pas été contactée.

Point d’intégration à traiter en priorité : `ApplicationContext` enregistre agenda, patients, authentification/administration et facturation, mais aucune création/enregistrement de `ConsultationService`, `OrdonnanceService`, `CertificatService` ni des repositories correspondants n’apparaît dans le fichier inspecté. Le parcours standard lancé par `App` ne montre donc pas le câblage M4/M5 et ne permet pas de confirmer le flux clinique complet. Une interface clinique distincte existe, mais son chemin de démarrage complet doit être vérifié avec une configuration JDK et une base de test.

## 2. Audit de structure

Le projet est une application Java Swing organisée en `ui`, `dto`, `service`, `domain`, `repository`, `config` et `shared`, avec Maven (`pom.xml`), scripts SQL dans `src/main/resources` et cinq classes de test sous `src/test/java`. L’entrée est `ma.dentalsoft.App`. Les repositories MySQL utilisent JDBC ; plusieurs services partagent `JdbcTransactionManager`.

Le `pom.xml` configure Java **27** et une règle Enforcer `[27,28)`, malgré le contexte fonctionnel initial annonçant Java 17+. La dépendance JDBC est MySQL Connector/J 8.0.33, BCrypt est utilisé pour les mots de passe et JUnit Jupiter 5.10.2 est déclaré. Ce décalage de version est un obstacle d’exécution confirmé dans cet environnement.

Configuration et schéma : `application.properties` fournit une configuration locale d’exemple avec MySQL `localhost`, base `dentalsoft_db`, utilisateur `root` et mot de passe vide. `schema.sql` définit notamment les tables patient/dossier, rendez-vous, consultations, actes/interventions, médicaments, ordonnances/prescriptions, certificats, factures/paiements. `facturation.sql` ajoute une table complémentaire de lignes de facture. Aucune connexion réelle ni comparaison contre un schéma installé n’a été effectuée.

Inspection TODO/FIXME : aucun TODO/FIXME évident n’a été relevé par recherche. Des classes `Fake*` existent pour indicateurs et consultation lookup ; leur présence ne prouve pas qu’elles soient en production. `FakeConsultationLookup` n’est pas utilisé par le wiring visible de `ApplicationContext`.

## 3. Résultats par module

Statuts employés : PASS, FAIL, PARTIAL, NOT IMPLEMENTED, BLOCKED, NOT TESTED. Une fonctionnalité déclarée PASS exigerait une exécution constatée ; aucune n’a pu être déclarée PASS dans cet audit.

### M1 — Fondations / administration

| Fonctionnalité | Statut | Constat |
|---|---|---|
| Point d’entrée Swing | PARTIAL | `App.main` utilise `SwingUtilities.invokeLater`, vérifie `ApplicationContext.isReady()` puis ouvre le login. L’exécution est bloquée par l’environnement JDK/Maven et la base n’a pas été testée. |
| Chargement configuration et JDBC | PARTIAL | Implémenté dans `ApplicationContext` / `JdbcConnectionFactory`; paramètres par défaut visibles. Connexion valide/invalide non testée. |
| Assemblage des composants | PARTIAL | Beans visibles pour agenda, patients, sécurité, administration et `GestionFacturation`. Les services cliniques et documents ne sont pas enregistrés dans le contexte inspecté. |
| Authentification, rôles, privilèges | NOT TESTED | Services, contrôleurs, BCrypt et `SessionManager` existent. Authentification valide/invalide et accès non autorisé non exécutés. |

### M2 — Patients

| Fonctionnalité | Statut | Constat |
|---|---|---|
| CRUD/recherche et dossier médical | PARTIAL | Vues, contrôleur, services et repositories sont présents. Les cas de création, recherche, modification, archivage/suppression, validation, doublon et persistance ne sont pas exécutés. |
| Association au dossier médical | PARTIAL | `PatientService`, `DossierMedicalService` et repositories dédiés sont câblés dans `ApplicationContext`. Intégrité effective non testée en base. |

### M3 — Agenda

| Fonctionnalité | Statut | Constat |
|---|---|---|
| Rendez-vous et indisponibilités | PARTIAL | `AgendaServiceImpl`, repositories, contrôleur et vue existent et sont assemblés. Création/modification/annulation, conflits de créneaux et dates invalides non testés. |
| Transitions de statut | PARTIAL | Le service clinique vérifie certains états (`ARRIVE`, `EN_COURS`); tests base de données et parcours UI non exécutés. |

### M4 — Consultations

| Fonctionnalité | Statut | Constat |
|---|---|---|
| Création/validation | PARTIAL | `ConsultationServiceImpl` vérifie le rôle/privilège, le dossier actif et, si rendez-vous fourni, sa correspondance dossier/médecin et son statut. Aucun test runtime exécuté. |
| Actes/interventions | PARTIAL | Services et repositories existent ; ajout et persistance dans un parcours complet non vérifiés. |
| Intégration avec `App` | BLOCKED | Le `ApplicationContext` inspecté ne crée pas le service clinique. Une UI clinique séparée existe mais son démarrage et son wiring complet restent à établir. |

### M5 — Documents, prescriptions et certificats

#### A. Médicaments

| Fonctionnalité | Statut | Constat |
|---|---|---|
| Gestion catalogue et activation | PARTIAL | Contrôleur, service, vue et repository présents. Opérations et persistance non exécutées. |
| Bloquer médicament inactif en prescription | PARTIAL | `OrdonnanceServiceImpl.addPrescription` recherche parmi les médicaments actifs avant insertion. Non testé contre MySQL/UI. |

#### B. Prescriptions

| Fonctionnalité | Statut | Constat |
|---|---|---|
| Consultation associée | PARTIAL | Le service dépend d’un `ConsultationLookup`; `ValidatedConsultationLookup` accepte une consultation `VALIDEE`. Le wiring de ce lookup et du service d’ordonnance n’est pas visible dans le `ApplicationContext` inspecté. |
| Quantité, fréquence et durée | PARTIAL | `addPrescription` normalise la fréquence et appelle le repository ; validation exacte quantité/durée doit être confirmée dans le reste du service/repository et testée. |
| Émission et immutabilité | PARTIAL | `emit` utilise transaction, verrouillage (`findByIdForUpdate`) et refuse un état déjà émis ; `requireDraft` bloque la modification. Aucun test réel effectué. |
| Aperçu/impression et snapshots | PARTIAL | Génération HTML et `HtmlEscaper` existent. Exactitude des données, réimpression et absence d’effet financier non testées. |

#### C. Certificats

| Fonctionnalité | Statut | Constat |
|---|---|---|
| Dates et durée inclusive | PARTIAL | `validatePeriod` autorise dates égales et rejette fin antérieure ; impression calcule `DAYS.between + 1`. Cas limites non exécutés. |
| Émission/immutabilité | PARTIAL | `updateDraft` et `emit` exigent le statut brouillon ; impression exige un certificat émis. Non testé en base/UI. |
| Motif | PARTIAL | Motif vide normalisé à `null`, limite de 500 caractères. La demande de motif obligatoire n’est pas satisfaite par cette règle. |
| Consultation/patient | PARTIAL | Dépend du même `ConsultationLookup`; la source de données et l’association patient sont codées côté repository à vérifier en MySQL. |

#### D. Impression et intégration M4/M6

| Fonctionnalité | Statut | Constat |
|---|---|---|
| Preview / impression / réimpression | NOT TESTED | Services de documents et moteur HTML présents, aucune interface lancée ni impression observée. |
| Pas de doublon facture/paiement en réimpression | NOT TESTED | Le chemin de réimpression n’a pas été relié à une exécution de facturation. |
| Liaison document–consultation M4 | PARTIAL | Adaptateur `ValidatedConsultationLookup` vérifie statut `VALIDEE`; absence de câblage visible dans le contexte commun laisse l’intégration incomplète/non prouvée. |

### M6 — Facturation / paiements

| Fonctionnalité | Statut | Constat |
|---|---|---|
| Facturation et paiements | PARTIAL | `GestionFacturationJdbc` est enregistré dans `ApplicationContext`, dialogue Swing et schéma existent. Création de facture, validation, paiement, solde et idempotence non exécutés. |
| Relation consultation/facture | PARTIAL | Clé étrangère dans `schema.sql`; intégrité de bout en bout non vérifiée. |

## 4. Tests globaux d’intégration

Le parcours complet demandé (connexion → patient → rendez-vous → consultation → actes → facture → paiement → ordonnance → médicaments → certificat → impression) est **BLOCKED** : la compilation ne démarre pas sous le JDK courant, aucune base de test ni identifiants dédiés n’ont été établis, et le câblage M4/M5 manque dans le `ApplicationContext` examiné.

Les scénarios d’erreur (patient absent, rendez-vous invalide/non confirmé, consultation invalide, médicament absent/inactif, données de prescription/certificat/paiement incorrectes, utilisateur non autorisé) sont **NOT TESTED** en runtime. Certaines validations sont visibles dans les services, mais leur présence seule ne constitue pas un résultat de test.

## 5. Compilation et tests JUnit

Commande exécutée : `mvn test`.

**Résultat : FAIL avant compilation.** Maven Enforcer refuse le JDK courant avec le message `DentalSoft doit être construit avec le JDK 27.` Aucun test JUnit n’a donc été exécuté. Je n’ai pas lancé `mvn clean`, qui supprimerait des artefacts générés ; la commande de test demandée a été tentée sans nettoyage.

Tests présents : `PatientServiceImplTest`, `ConsultationServiceImplTest`, `ConsultationAgendaMySqlIntegrationTest`, `ClinicalAccessTest`, `InterventionTest`. Résultats de chacun : **BLOCKED**, non démarrés en raison de l’échec Enforcer.

## 6. Vérification base de données

**BLOCKED / NOT TESTED.** Aucune connexion MySQL n’a été tentée et aucun SQL d’initialisation n’a été exécuté. Le fichier de configuration du dépôt cible `dentalsoft_db` en local avec `root`; cela ne permet pas de prouver qu’il s’agit d’une base de test. Aucune donnée n’a été écrite.

## 7. Bugs, incohérences et risques

### A-01 — Écart JDK annoncé/configuré

- **Module :** build/fondations.
- **Fichier/classe :** `pom.xml`, configuration Maven Enforcer/compiler.
- **Méthode :** règle `requireJavaVersion`.
- **Problème :** le projet impose Java 27 alors que le contexte projet indique Java 17+. Cette incompatibilité empêche les tests dans l’environnement courant.
- **Reproduction :** exécuter `mvn test` avec un JDK inférieur à 27.
- **Attendu :** compilation et tests avec le JDK pris en charge annoncé.
- **Observé :** arrêt Enforcer avant compilation.
- **Correction suggérée :** aligner la documentation, le runtime cible et la règle Enforcer sur une version Java effectivement disponible et officiellement retenue.

### A-02 — Câblage des modules clinique et documents absent du contexte visible

- **Module :** M4/M5/intégration.
- **Fichier/classe :** `config/ApplicationContext.java`.
- **Méthode :** constructeur / initialisation des beans.
- **Problème :** les références trouvées enregistrent agenda, patients, sécurité, administration et facturation, mais pas les services/repos de consultations, actes, médicaments, ordonnances et certificats.
- **Reproduction :** lancer `App`; suivre `ApplicationContext`, puis chercher les beans M4/M5 demandés par les contrôleurs.
- **Attendu :** dépendances JDBC et services M4/M5 disponibles dans l’application démarrée.
- **Observé :** aucune création/enregistrement correspondante dans le contexte inspecté ; le parcours intégré n’est pas démontré.
- **Correction suggérée :** ajouter le wiring cohérent des repositories, services, lookup validé et contrôleurs au point de composition réellement utilisé, puis tester le démarrage complet.

### A-03 — Configuration DB d’exemple ne prouve pas un environnement sûr de test

- **Module :** fondations / données.
- **Fichier/classe :** `src/main/resources/application.properties`.
- **Méthode :** paramètres JDBC.
- **Problème :** cible locale `dentalsoft_db`, utilisateur `root`, mot de passe vide ; rien ne distingue une base de test d’une base contenant des données utilisateur.
- **Reproduction :** utiliser cette configuration pour initialiser ou tester sans contrôle externe.
- **Attendu :** tests isolés sur une base de test explicitement identifiée.
- **Observé :** environnement réel non vérifié ; aucune modification faite.
- **Correction suggérée :** fournir un profil/base de test dédiée et vérifier son identité avant les tests d’écriture.

### A-04 — Motif de certificat facultatif

- **Module :** M5 certificats.
- **Fichier/classe :** `service/certificats/impl/CertificatServiceImpl.java`.
- **Méthode :** `cleanMotif`.
- **Problème :** une chaîne vide devient `null` et peut être conservée, malgré le scénario métier demandant la saisie du motif.
- **Reproduction :** créer un brouillon de certificat avec motif vide.
- **Attendu :** rejet si le motif est obligatoire.
- **Observé :** service accepte et stocke potentiellement `null` (inféré du code, non exécuté).
- **Correction suggérée :** confirmer la règle métier puis valider le motif requis au service si nécessaire.

## 8. Recommandations prioritaires

1. **P0 —** Confirmer la version Java cible et aligner `pom.xml`/README/CI ; relancer compilation et tests sur cette version.
2. **P0 —** Vérifier le wiring runtime de M4 et M5 depuis le vrai point d’entrée ; connecter M5 au lookup des consultations validées et aux repositories JDBC.
3. **P0 —** Définir une base MySQL de test isolée ; ne pas exécuter `schema.sql`, `seed.sql` ni tests d’intégration en écriture avant preuve qu’il s’agit bien de cette base.
4. **P1 —** Compléter tests d’intégration M4→M5→M6 : consultation validée, prescription multi-médicament et émission, certificat inclusif, facture/paiement et réimpression sans doublon.
5. **P1 —** Tester les refus d’accès, transitions de statut, conflits de rendez-vous et données invalides via UI/service/repository.
6. **P2 —** Aligner la règle de motif de certificat avec les exigences métier et couvrir le cas par test.

## 9. Conclusion et résumé des tests

**Conclusion : intégration complète non prouvée ; DentalSoft ne peut pas être déclaré prêt pour démonstration fonctionnelle sur la base de cet audit.** Les sources montrent une implémentation substantielle, mais l’obstacle JDK bloque toute validation compilée, le câblage M4/M5 n’est pas visible dans le contexte commun et la base n’a pas été testée. Le module M5 contient des règles utiles (consultation validée via adaptateur, médicament actif, brouillon/émission, dates inclusives) mais aucune n’a été validée par exécution.

### Résumé des tests

| Vérification | Statut | Résultat |
|---|---|---|
| Branche Git / état initial | PASS | `develop`, arbre propre, aucune action Git modificatrice. |
| Audit statique des sources/configuration/SQL/tests | PASS | Inspection réalisée ; conclusions limitées au contenu observé. |
| `mvn test` | FAIL | Échec Enforcer : JDK 27 requis ; compilation et JUnit non démarrés. |
| Tests JUnit individuels | BLOCKED | Non exécutés à cause de l’échec Maven préalable. |
| Connexion MySQL et persistance | BLOCKED | Aucune connexion ; base de test non identifiée. |
| Parcours UI bout en bout | NOT TESTED | Application non lancée. |
| Parcours intégré M4→M5→M6 | BLOCKED | Wiring non établi dans le contexte inspecté ; environnement d’exécution indisponible. |

