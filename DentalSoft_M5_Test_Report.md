# DentalSoft M5 — Rapport de tests après corrections

Branche : `fix/integration-m5-audit`  
Date : 19 décembre 2026

## Modifications M5 concernées

- `OrdonnanceServiceImpl.addPrescription` valide maintenant quantité strictement positive, durée strictement positive et fréquence non blanche avant l’appel au repository. La validation existante dans `emit` est conservée.
- `CertificatServiceImpl.cleanMotif` rejette maintenant motif nul/blanc. La validation de période autorise encore le même jour, rejette fin antérieure, et `preparePrint` calcule la durée inclusive.
- `MedicamentView` filtre localement le catalogue chargé sur nom, forme et principe actif.
- Nouveau `DocumentationLauncher` crée les contrôleurs/services M5 avec le JDBC partagé, réutilise `ClinicalModule.consultationLookup()` et présente médicaments, ordonnances et certificats dans des onglets depuis le dashboard. Accès limité au médecin avec `CLINICAL_READ` et `CLINICAL_WRITE`.
- `schema.sql` ajoute `principe_actif`, contraintes de quantité/durée et cohérence de dates ; snapshot ordonnance reste `NOT NULL`.

## Tests JUnit exécutés

| Domaine | Statut | Evidence |
|---|---|---|
| Ajout prescription valide et multi-lignes | PASS | `OrdonnanceServiceValidationTest.acceptsValidLinesAndMultipleMedications` |
| Quantité zéro/négative rejetée à l’ajout | PASS | `rejectsInvalidLineDataAtInsertion` |
| Fréquence blanche rejetée | PASS | `rejectsInvalidLineDataAtInsertion` |
| Durée zéro/négative rejetée à l’ajout | PASS | `rejectsInvalidLineDataAtInsertion` |
| Médicament inactif rejeté | PASS | `rejectsInactiveMedicationAndInvalidConsultation` |
| Consultation non admissible rejetée | PASS | même test, lookup simulé |
| Modification/réémission d’une ordonnance émise | PASS | `issuedPrescriptionCannotBeChanged` |
| Motif certificat nul/blanc rejeté | PASS | `CertificatServiceValidationTest.requiresMotiveAndValidDates` |
| Fin antérieure au début rejetée, consultation incorrecte rejetée | PASS | même test |
| Durée certificat inclusive : 1 et 3 jours | PASS | `allowsSameDayAndInclusiveDurationInDocument` inspecte le HTML généré |
| Test JDBC clinique | BLOCKED | Ignoré sans `-Djdbc.test.url=jdbc:mysql://host/db_test`; aucun serveur/base test explicitement configuré. |
| Médicament JDBC / snapshots / migrations | NOT TESTED | Nécessite MySQL test dédié ; aucune migration exécutée. |
| Aperçu Swing, impression papier et réimpression | NOT TESTED | UI non lancée ; tests ci-dessus portent sur génération HTML/service seulement. |
| Réimpression sans effets facture/paiement | PARTIAL | `preparePrint` ne dépend pas des services billing dans le chemin inspecté ; aucune DB/UI e2e exécutée. |

Commande globale `mvn test` : **BUILD SUCCESS**, 22 tests, 0 failures, 0 errors, 1 skipped (test d’intégration MySQL). Les validations unitaires présentées ci-dessus n’utilisent pas de base.

## Limites importantes

Les tests sont unitaires avec faux repositories/lookup pour les règles M5 ; ils ne prouvent pas le SQL réel, les contraintes MySQL, la navigation Swing ni l’impression. Le test MySQL existant a été sécurisé pour exiger une URL explicite vers une base suffixée `_test` et pour rollback sa transaction. Il n’est pas exécuté dans cet environnement faute de configuration dédiée.
