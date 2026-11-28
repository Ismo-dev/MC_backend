# Matching et mise en relation — cahier des charges v2.0, §4.5

## Score de correspondance (décision D3)

Score de 0 à 100, calculé **par le serveur** (`ScoreCorrespondance`, `MatchingService`) :

| Critère | Poids | Calcul (sur 100) |
|---|---|---|
| Compétences | 40 % | part des compétences du besoin détenues au niveau minimum demandé |
| Vérification | 30 % | moyenne sur les compétences demandées : VALIDEE 100 · TESTEE 70 · EN_COURS 30 · autres 0 |
| Proximité | 20 % | même commune 100 · même cercle 70 · même région 40 · ailleurs ou diaspora 0 ; besoin sans lieu : 100 |
| Expérience | 10 % | années d'expériences liées à ces compétences : 0 an = 0, 5 ans et plus = 100, linéaire entre les deux |

Une compétence déclarée satisfait une exigence si c'est le même nœud DOME ou un nœud plus précis en dessous (une
compétence de niveau 5 satisfait le métier de niveau 4 qui la contient). Le niveau retenu est le niveau validé s'il
existe, sinon le niveau déclaré.

- `GET /api/v1/matching/besoins/{besoinId}` : talents visibles classés par score (100 au plus), avec les quatre
  sous-scores (`scoreCompetences`, `scoreVerification`, `scoreProximite`, `scoreExperience`) et les compétences
  correspondantes ou manquantes.
- Suivi des talents (`/api/v1/suivi-talents`) : le score et son détail JSON (`detailsCorrespondance`, avec les poids)
  sont recalculés à chaque création ou modification. Les champs `scoreCorrespondance` et `detailsCorrespondance`
  envoyés par le client sont **ignorés** (gardés dans la requête pour la compatibilité des clients).

## Anonymat jusqu'à l'accord du talent

Une organisation ne voit d'un talent qu'un pseudonyme stable, `Profil-` suivi des 8 premiers caractères de son
identifiant, **tant que le talent n'a pas accepté** une de ses demandes de mise en relation :

| Réponse | Avant acceptation | Après acceptation (`ACCEPTEE`) |
|---|---|---|
| Recherche, matching | pseudonyme | pseudonyme (listes toujours anonymes) |
| Suivi des talents : `citoyenNomComplet` | pseudonyme | prénom et nom |
| Demande de mise en relation : `destinataireNomComplet` | pseudonyme | prénom et nom |
| Demande : `destinataireTelephone`, `destinataireEmail` | `null` | coordonnées du talent |

L'administration et le talent lui-même voient toujours le nom. Le talent voit le nom de l'organisation qui le
sollicite (`demandeurNomComplet`, à défaut l'email du compte demandeur).
