# Référentiel DOME — cahier des charges v2.0, §2.1

Le référentiel suit le **Dictionnaire Opérationnel des Métiers et Emplois** de l'ANPE (note de présentation, mai
2026 ; portail <https://domeanpe.ml>). Une table unique auto-référencée `dome_node` porte 5 niveaux :

| Niveau | Nom (DOME) | Code | Exemple | Entité Java | Déclarable |
|---|---|---|---|---|---|
| 1 | Branche d'activités (NAEMA révisée, 26 branches) — le « secteur » de l'application | 2 chiffres | `12` TRANSPORTS | `BrancheActivite` | non |
| 2 | Famille professionnelle | 4 chiffres | `1202` TRANSPORTS ROUTIERS | `FamilleProfessionnelle` | non |
| 3 | Sous-famille professionnelle | 6 chiffres | `120201` TRANSPORTS ROUTIERS DE PASSAGERS | `SousFamilleProfessionnelle` | non |
| 4 | Métier / emploi, avec sa fiche | 8 chiffres | `12020105` LOGISTICIEN | `Metier` + `FicheMetier` | **oui** |
| 5 | Compétence opérationnelle (propre à MaliCompétences) | code du métier + `-NN` | `12020105-01` | `CompetenceOperationnelle` | **oui** |

Règles (note §5 et §6) : un nœud de niveau N a pour parent un nœud de niveau N-1 ; un code commence par le code de
son parent ; un code est unique. Un nœud **sans code** est provisoire (référentiel converti en attendant le fichier
officiel). Les niveaux 4 et 5 sont ceux que les citoyens déclarent, que les besoins demandent, que les QCM évaluent
et que le matching compare ; les tableaux de bord agrègent aux niveaux 1 à 3. Les opportunités ciblent un secteur =
une branche (niveau 1).

## Fiche emploi / métier

Une fiche par métier (table `fiche_metier`), avec les rubriques de la note (§3.4) et du portail : code ROAME,
différentes appellations, à ne pas confondre, définition, conditions générales d'exercice, conditions d'accès,
savoir (compétences techniques de base), tâches principales, compétences associées, capacités liées à l'emploi
(savoir-être), activités spécifiques, lieux d'exercice, conditions particulières de travail, moyens d'exercice.
Seule une fiche **publiée** est visible du public.

## Contenu actuel (décision D1, migration V17)

- Les **26 branches officielles** (codes `01` à `26`).
- L'exemple de la note : `1202` > `120201` > `12020105` LOGISTICIEN.
- Le référentiel provisoire (V15) rattaché aux branches : ses anciens « domaines » deviennent des familles sans code
  (ex. « Numérique et télécoms » sous `15` INFORMATION ET COMMUNICATION). Les identifiants des métiers et compétences
  sont conservés : profils, besoins, tests et indicateurs restent valides.

## Arrivée des vraies données : import du fichier de l'ANPE

`POST /api/v1/admin/dome/import` (multipart, champ `fichier`, `.csv` ou `.xlsx`, paramètre `simulation=true` pour
contrôler sans rien enregistrer). Modèle : `GET /api/v1/admin/dome/import/modele.csv`.

- Une ligne par nœud. Colonnes obligatoires : `code` (ou `code_dome`) et `intitule` (ou `libelle`). Casse et accents
  des en-têtes indifférents.
- Colonnes facultatives : `definition`, et pour un métier les rubriques de la fiche, sous les noms du portail
  (`differentes_appellations`, `a_ne_pas_confondre`, `conditions_generale_exercice`, `conditions_acces_metier`,
  `savoir`, `taches_principales_realisees`, `competences_associees`, `capacites_liees_emploi`,
  `activites_specifiques`, `lieux_exercice`, `conditions_particulieres_travail`, `moyens_exercice`, `code_roame`,
  `statut_publie` — vide ou « oui » = publiée) ; `parcours` (FORMEL, INFORMEL) pour une compétence.
- Le niveau se déduit du code, le parent se retrouve par le préfixe (dans le fichier, quel que soit l'ordre des
  lignes, ou dans la base).
- **Réimporter** une nouvelle version met à jour les nœuds existants par leur code : aucun doublon, aucune
  référence cassée.
- Lignes refusées (listées avec leur numéro) : code de forme inconnue, intitulé vide, parent introuvable, code ou
  intitulé en double. Les autres lignes sont importées.

Après l'import officiel, les familles provisoires (sans code) peuvent être désactivées ou leurs métiers rattachés
aux sous-familles officielles par `PUT /api/v1/admin/dome/noeuds/{id}`.

## API

| Méthode | Adresse | Accès | Rôle |
|---|---|---|---|
| GET | `/api/v1/dome/noeuds` | public | branches (niveau 1), par code |
| GET | `/api/v1/dome/noeuds?parentId=…` | public | enfants d'un nœud |
| GET | `/api/v1/dome/noeuds/{id}` | public | un nœud et son chemin complet |
| GET | `/api/v1/dome/recherche?q=…&niveaux=4,5` | public | autocomplétion par nom ou début de code |
| GET | `/api/v1/dome/fiches/{codeDome}` | public (fiches publiées) ; administration (toutes) | fiche emploi / métier |
| POST / PUT / DELETE | `/api/v1/admin/dome/noeuds[/{id}]` | ADMIN, SUPER_ADMIN | gestion de l'arborescence (code contrôlé) |
| PUT | `/api/v1/admin/dome/fiches/{metierId}` | ADMIN, SUPER_ADMIN | saisie d'une fiche |
| POST | `/api/v1/admin/dome/import` | ADMIN, SUPER_ADMIN | import du fichier DOME |
| GET | `/api/v1/admin/dome/import/modele.csv` | ADMIN, SUPER_ADMIN | modèle de fichier |

Les lectures publiques sont mises en cache (ETag) pour la consultation hors-ligne. Les anciens écrans
`/api/v1/admin/referentiel/secteurs|metiers|competences` restent utilisables : un secteur y est une branche ; un
métier créé par eux reçoit une famille et une sous-famille provisoires de même nom.
