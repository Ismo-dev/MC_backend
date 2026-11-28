# Tests numériques (QCM) et journal de validation — cahier des charges v2.0, §4.3

## Passer un QCM (citoyen, `profile:manage_own`)

1. `POST /api/v1/tests-numeriques/{testId}/sessions` → **201** : questions tirées au hasard dans la banque du test,
   sans les bonnes réponses, avec `debut`, `echeance` (heure du serveur) et `dureeMinutes`.
   Redemander pendant que la session est ouverte renvoie **la même** session (reprise après coupure réseau).
2. `POST /api/v1/tests-numeriques/sessions/{sessionId}/reponses` avec
   `{"reponses": {"<questionId>": ["<propositionId>", …]}}` → **200** : résultat corrigé côté serveur
   (`score`, `reussi`). Seules les questions tirées comptent.

Au-dessus du seuil de la compétence (60 % par défaut), la compétence passe **automatiquement** en `TESTEE`
(badge « Compétence Testée ») et une preuve `TEST_NUMERIQUE` est créée.

| Situation | Réponse |
|---|---|
| Test non publié, sans questions, compétence non déclarée | 409 |
| Réponses après l'échéance (+ 30 s de marge de transmission) | 409, la session expire et compte comme un échec |
| Nouvelle tentative moins de 24 h après un échec | 429 avec la date de la prochaine tentative possible |
| Session déjà remise | 409 |
| Banque modifiée pendant le passage | 409, tentative annulée (non comptée) |

Compatibilité : `POST /api/v1/tests-numeriques/{testId}/resultats` reste accepté mais remet les réponses de la
**session ouverte** du citoyen ; sans session démarrée il répond 409.

`GET /{testId}/questions` et `GET /questions/{id}/propositions` sont réservés à `test:manage_bank` (sinon un
candidat verrait toute la banque).

## Banque de QCM (`test:manage_bank`)

`/api/v1/admin/tests-numeriques` (création, modification, publication via `actif`, archivage) accepte en plus
`dureeMinutes` (1 à 180, 15 par défaut) et `nombreQuestions` (questions tirées ; vide = toute la banque).

## Journal de validation

`GET /api/v1/citoyen-competences/{id}/journal` (le citoyen propriétaire, `skill:evaluate`, l'administration) :
historique immuable de la compétence, du plus ancien au plus récent.

| Champ | Contenu |
|---|---|
| `action` | DECLARATION, PREUVE_DEPOSEE, EVALUATION_DEMANDEE, TEST_REUSSI, VALIDATION, REJET, CORRECTION, ECHEANCE |
| `methode` | type de preuve ou de validation (DIPLOME_VERIFIE, MAITRE_ARTISAN, TEST_NUMERIQUE…) |
| `etatAvant` / `etatApres` | états de la compétence (§4.2) |
| `auteurId` | compte à l'origine ; `null` = système (QCM corrigé automatiquement, échéance) |
| `motif` | commentaire de la décision, score du QCM… |
| `validationId` | demande de validation concernée |

Une entrée n'est jamais modifiée ni supprimée : une correction (contestation acceptée) ajoute une entrée `CORRECTION`.
