# DentalSoft — Intégration des patients M2 à M6

## Mise à jour — intégration M5 complétée dans les sources

Cette section complète le diagnostic initial plus bas.

### Changements M5

- Nouveau composant partagé `ui/view/patient/PatientConsultationPicker.java` charge les patients actifs avec `PatientController.search`, puis charge les consultations validées après sélection d’un patient. Changer de patient réinitialise les consultations disponibles. Aucune saisie d’identifiant technique n’est demandée.
- `ConsultationRepo.findValidatedByPatientId` et `ConsultationRepoImpl` chargent par JDBC les consultations `VALIDEE` via la relation `dossiers_medicaux.id_patient`; le SQL reste au repository.
- `ConsultationService.findValidatedByPatientId` exige `CLINICAL_READ`, vérifie les privilèges patient et rejette les patients archivés avant de retourner les choix.
- `ValidatedConsultationLookup` expose les choix et revalide l’appartenance patient/consultation + statut au moment de la création.
- `OrdonnanceServiceImpl` et `CertificatServiceImpl` offrent `createDraftForPatient`; ces opérations refusent les consultations d’un autre patient ou non validées et exigent les permissions médecin existantes.
- `OrdonnanceView` et `CertificatView` utilisent le sélecteur commun. Le lanceur transmet `PatientController`; aucun SQL n’a été ajouté aux vues.

### Tests de cette mise à jour

| Scénario | Statut | Test |
|---|---|---|
| Patient sans consultation validée | PASS | `ConsultationPatientEligibilityTest.returnsNoOptionsForPatientWithoutValidatedConsultations` |
| Plusieurs consultations pour un patient | PASS | `returnsAllValidatedConsultationsForSelectedPatient` |
| Changement de patient / options recalculées | PASS | `patientChangeReturnsOnlyThatPatientsConsultationsAndPreventsMismatches`; `PatientConsultationPickerTest` |
| Consultation d’un autre patient rejetée | PASS | test d’association ci-dessus et tests création services ordonnance/certificat |
| Consultation non admissible (non validée/non listée) | PASS | lookup d’association retourne faux si consultation absente de la liste validée |
| Patient archivé | PASS | `archivedPatientAndInsufficientPermissionsAreRejected` |
| Permissions insuffisantes | PASS | même test, absence de `CLINICAL_READ` |
| Options chargées dans le sélecteur Swing | PASS (test composant) | `PatientConsultationPickerTest.loadsPatientsAndChangesEligibleConsultationOptionsWithPatient` |
| `mvn clean compile` | PASS | Compilation de 208 fichiers principaux avec Java 21. |
| `mvn test` | PASS avec skip DB | 29 tests, 0 failure, 0 error, 1 skipped (MySQL). |
| Test manuel des fenêtres M5 | NOT TESTED | Aucune session graphique MySQL n’a été lancée ; la compilation du code Swing ne prouve pas l’exécution visuelle. |
| Test des requêtes et FK en MySQL | BLOCKED | Aucune URL de base disposable `*_test` configurée ; aucun accès à une base réelle ou inconnue. |

### Fichiers ajoutés/modifiés pour M5

- Ajout : `src/main/java/ma/dentalsoft/ui/view/patient/PatientConsultationPicker.java`.
- Ajout : `src/test/java/ma/dentalsoft/service/clinical/ConsultationPatientEligibilityTest.java` et `src/test/java/ma/dentalsoft/ui/view/patient/PatientConsultationPickerTest.java`.
- Modifiés : API/impl de `ConsultationRepo`, `ConsultationService`, `ConsultationLookup`, `OrdonnanceService`, `CertificatService`; `ConsultationRepoImpl`, `ConsultationServiceImpl`, `ValidatedConsultationLookup`, `FakeConsultationLookup`, services M5, controllers M5, vues Ordonnance/Certificat et `DocumentationLauncher`.

### Verdict mis à jour

La correction des parcours M5 est **implémentée et couverte par tests unitaires/service et un test Swing de composant**. L’intégration MySQL et le lancement manuel des fenêtres restent **NOT TESTED/BLOCKED** ; ne pas considérer ces tests comme preuve de persistance ou d’affichage dans une session DentalSoft complète.

Branche : `fix/integration-m5-audit`  
Date : 19 décembre 2026

## Diagnostic

La source commune existe déjà : `PatientController` → `PatientService` → `PatientRepo` / `PatientRepoImpl`, avec résultats paginés `PatientPageDto`/`PatientSummaryDto` et modèle `Patient`. `ApplicationContext` assemble et expose le `PatientService`/`PatientController` avec la connexion JDBC commune. Il n’y a pas de `RepositoryFactory` dans ce projet.

La différence observée était dans les écrans :

- **Agenda** faisait son propre `SELECT patients JOIN dossiers_medicaux` dans `MainWorkspaceFrame`, puis un second SQL pour retrouver le dossier. Cette requête était dans Swing au lieu d’emprunter la source patient commune.
- **M4 Consultations** demandait un `id_dossier` numérique au clavier ; aucune sélection patient n’était proposée.
- **M5 Ordonnances et certificats** demandent un `id_consultation`. Ces documents sont liés à une consultation, qui est liée au dossier puis au patient par les FK, mais leurs formulaires ne proposent pas de sélection patient→consultation. Le tableau des certificats affiche déjà le nom du patient ; la liste des ordonnances identifie surtout la consultation.
- **M6 Facturation** filtrait par un ID patient en texte et demandait un ID consultation pour créer une facture. La liste des factures affiche déjà le patient et le repository facture suit `consultation → dossier → patient`.

Relations confirmées par le schéma : `patients.id_patient → dossiers_medicaux.id_patient → consultations.id_dossier → rdv.id_rdv` (facultatif), puis `ordonnances.id_consultation`, `certificats.id_consultation`, `factures.id_consultation`. Les paiements sont rattachés à `factures.id_facture`. Aucune table document/facture ne doit créer une relation patient redondante.

## Corrections effectuées

- `MainWorkspaceFrame.editAppointment` utilise désormais `PatientController.search` pour alimenter les choix patient de l’Agenda. La requête SQL de sélection des patients a été retirée de cet écran.
- `PatientController` expose `dossierIdForPatient`; `PatientService` vérifie le privilège `PATIENT_READ`, que le patient existe et n’est pas archivé, puis fournit son vrai dossier. Le contrôleur Swing ne construit plus ce lien avec une requête SQL.
- `ClinicalModule` réutilise le `PatientService` de `ApplicationContext` quand il est fourni ; `ClinicalLauncher` et `DocumentationLauncher` lui transmettent ce bean au lieu de construire un second service patient.
- M4 charge les patients actifs via le service partagé et affiche une ComboBox nominative. À la création d’une consultation, le contrôleur résout le `dossier_id` depuis le vrai `patient_id`. Le bouton d’actualisation recharge patients et consultations.
- `FacturationDialog` utilise une ComboBox alimentée par `PatientController.search` pour filtrer la liste et la situation financière. La création d’une facture reste liée à une consultation validée, comme l’exige le modèle métier.

## Fichiers modifiés

- `src/main/java/ma/dentalsoft/service/patient/api/PatientService.java`
- `src/main/java/ma/dentalsoft/service/patient/impl/PatientServiceImpl.java`
- `src/main/java/ma/dentalsoft/ui/modules/patient/controller/api/PatientController.java`
- `src/main/java/ma/dentalsoft/ui/modules/patient/controller/impl/PatientControllerImpl.java`
- `src/main/java/ma/dentalsoft/service/clinical/ClinicalModule.java`
- `src/main/java/ma/dentalsoft/ui/modules/clinical/ClinicalLauncher.java`
- `src/main/java/ma/dentalsoft/ui/modules/clinical/controller/ClinicalController.java`
- `src/main/java/ma/dentalsoft/ui/modules/clinical/view/ClinicalWorkspaceFrame.java`
- `src/main/java/ma/dentalsoft/ui/modules/dashboard/view/MainWorkspaceFrame.java`
- `src/main/java/ma/dentalsoft/ui/modules/billing/view/FacturationDialog.java`

## Tests et vérification

| Vérification | Statut | Résultat |
|---|---|---|
| Compilation Java 21 via `mvn test` | PASS | 207 sources principales et 7 sources de test compilent. |
| Suite JUnit existante | PASS | 22 tests, 0 failure, 0 error, 1 skipped (test MySQL sans URL `jdbc.test.url`). |
| Requêtes/listes PatientRepo | PARTIAL | Le service commun existant alimente les nouveaux contrôles ; aucune base dédiée pour tester la persistance. |
| Agenda ComboBox | NOT TESTED | Code basculé sur PatientController, interface non lancée. |
| M4 ComboBox et relation patient→dossier | NOT TESTED | Compilation seulement ; aucun test d’intégration JDBC actif. |
| M5 Ordonnances patient→consultation | NOT IMPLEMENTED | Il manque un sélecteur patient qui liste seulement les consultations validées de ce patient et transmet leur ID au document. |
| M5 Certificats | PARTIAL | Le certificat affiche le nom patient dans les lignes existantes et le document garde la FK consultation. Le formulaire demande toujours un ID consultation. |
| M6 ComboBox de filtre patient | NOT TESTED | Code alimenté via PatientController ; UI et permissions réelles non exercées. |
| FK et patient_id en MySQL | BLOCKED | Aucune base MySQL explicitement disposable configurée ; aucun accès DB effectué dans cette tâche. |
| Tests manuels Swing | BLOCKED | Aucun lancement graphique effectué. |

## Résultat honnête

**Le problème n’est pas déclaré entièrement résolu.** La source patient commune est désormais utilisée pour les sélecteurs M4 et M6 et pour l’Agenda, mais M5 n’a pas encore de parcours de sélection patient→consultation dans les formulaires de création. Aucun résultat de test UI/MySQL ne prouve l’apparition réelle d’un patient dans les fenêtres. Pour conclure, il faut ajouter ce sélecteur M5, puis lancer chaque module avec une base `*_test` dédiée et vérifier le même `patient_id` à travers les FK.

## Vérification manuelle proposée

1. Configurer une base MySQL jetable dédiée dont le nom finit par `_test`; appliquer le schéma/migrations de test uniquement sur cette base.
2. Lancer DentalSoft avec un utilisateur disposant de `PATIENT_READ`, `CLINICAL_READ`, `CLINICAL_WRITE` et des privilèges Agenda/Facturation nécessaires.
3. Créer un patient dans Gestion des patients ; rouvrir ou actualiser le choix patient Agenda et créer un rendez-vous.
4. Dans M4, actualiser les patients, sélectionner le même patient par nom/ID et créer une consultation ; vérifier le dossier associé.
5. Dans M5, vérifier que Certificat affiche ce patient pour sa consultation ; compléter ensuite le sélecteur Ordonnance manquant avant validation complète.
6. Dans M6, sélectionner le patient dans le filtre, comparer les factures et leur situation financière. Créer/valider facture seulement avec une consultation test validée.
7. Contrôler `patients.id_patient`, `dossiers_medicaux.id_patient`, `rdv.id_dossier`, `consultations.id_dossier`, puis les IDs de consultation dans ordonnances/certificats/factures.
