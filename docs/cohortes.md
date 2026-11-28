# Import par cohortes — cahier des charges v2.0 (`cohort:bulk_import`, §4.3)

Une organisation **accréditée** (statut APPROUVEE) à qui un SuperAdmin/Admin a délégué `cohort:bulk_import`
(rattachée à cette organisation, voir `docs/permissions.md`) importe les travailleurs ou apprenants qu'elle a
formés et certifiés pour **une compétence**. Chaque membre reçoit la compétence **VALIDEE** par la méthode
`COHORTE` : statut « Certifié par Organisation ».

## Fichier

CSV (séparateur `;` ou `,`, UTF-8) ou Excel `.xlsx` (première feuille), 5 000 personnes au plus.
Modèle : `GET /api/v1/cohortes/modele.csv`.

| Colonne | Obligatoire | Contenu |
|---|---|---|
| `telephone` | oui | numéro malien (`70000001`, `+22370000001`…) |
| `nom`, `prenom` | oui pour une personne pas encore inscrite | |
| `email` | non | |
| `niveau` | non | DEBUTANT, INTERMEDIAIRE, EXPERT (sinon : niveau de la cohorte) |

Casse et accents des en-têtes indifférents (`Téléphone`, `Prénom` acceptés).

## Import

`POST /api/v1/cohortes/import` (multipart) : `fichier`, `competenceId`, `intitule`, `niveau`,
`dateFormation?` (AAAA-MM-JJ), `dateExpiration?` (fin de validité → A_REVALIDER ensuite), `simulation?`.

- `simulation=true` → **200** : compte rendu sans rien enregistrer (à utiliser avant l'import réel).
- sinon → **201** : `{"cohorteId","lignes","importes","nouveauxComptes","erreurs":[{"ligne","message"}]}`.

Chaque ligne est contrôlée ; une ligne en erreur est signalée et ignorée, les autres sont importées :
numéro invalide ou en double dans le fichier, nom/prénom manquants, email invalide ou déjà utilisé,
numéro d'un compte qui n'est pas un citoyen, compétence déjà validée pour cette personne.

## Ce que vit chaque membre

- **Déjà inscrit** : la compétence est ajoutée si besoin puis passe VALIDEE ; la décision (`validation`, type
  COHORTE) et le journal de validation nomment l'organisation. Un message l'informe ; il peut contester.
- **Pas encore inscrit** : son compte est créé **inactif** avec la compétence certifiée. Il reçoit par
  WhatsApp/SMS un code de consentement (7 jours) et active lui-même son compte :
  `POST /api/v1/auth/activation` `{"identifiant":"<numéro>","code":"123456","motDePasse":"…"}` → session ouverte.
  Tant qu'il n'a pas consenti, son profil n'est visible de personne.

## Suivi

- `GET /api/v1/cohortes` : cohortes de l'organisation (toutes pour l'administration).
- `GET /api/v1/cohortes/{id}/membres` : membres, compte activé ou non (numéros masqués).
- `POST /api/v1/cohortes/{id}/membres/{citoyenId}/code-activation` : nouveau code pour un membre pas encore activé.

## Compte jamais activé : reprise par l'inscription (décision D8, option B)

Un compte créé par une organisation (cohorte) ou par un agent (enrôlement assisté) reste inactif tant que la
personne n'a pas consenti. Il ne bloque pas son numéro :

1. La personne s'inscrit elle-même (`POST /api/v1/auth/register`, rôle citoyen) avec ce numéro.
2. Aucun compte n'est créé. La réponse vaut `201` avec `compteEnAttente: true` et l'identifiant du compte en attente ;
   un code de consentement (objet `REPRISE_COMPTE`, valable 15 minutes) part sur le téléphone. Une seule émission
   par minute : une demande répétée reçoit la même réponse sans nouveau message.
3. Elle termine par `POST /api/v1/auth/activation` (numéro, code, mot de passe) : le compte est activé, la session
   s'ouvre, les certifications de cohorte sont conservées. Le code reçu prouve la possession du numéro et vaut
   consentement.

Les autres champs du formulaire d'inscription (nom, email…) ne remplacent pas le profil préparé ; la personne le
modifie ensuite depuis son profil. Une inscription en tant qu'organisation sur ce numéro reste refusée
(« numéro déjà utilisé »).

Impact web/mobile : après `register`, si `compteEnAttente` vaut `true`, ouvrir l'écran « Activer mon compte »
(code + mot de passe) au lieu de l'écran de vérification OTP.
