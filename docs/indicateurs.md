# Skills-Gap et portail public — cahier des charges v2.0, §1 et §4.6

## Calcul (à la demande, sans historique)

- **Offre** : citoyens **distincts** ayant une compétence VALIDEE encore valable.
- **Demande** : personnes recherchées (quantité) dans les besoins OUVERTS non expirés.
- **Écart** = offre − demande (négatif : pénurie).
- Territoire : commune du citoyen ou zone la plus précise du besoin, ramenée à la région (ou au District) ; sans zone,
  compté au niveau national seulement.

**Agrégation DOME** : chaque compétence est rattachée à son ancêtre du niveau demandé — 1 branche, 2 famille,
3 sous-famille, 4 métier (sans niveau : la compétence elle-même). Un citoyen qui a plusieurs compétences validées
sous le même nœud n'y est compté qu'une fois.

## Accès

| Méthode | Adresse | Accès | Contenu |
|---|---|---|---|
| GET | `/api/v1/indicateurs/skills-gap?niveau=1..5&noeudId=…` | `analytics:view_macro` | vue interne, non masquée, par nœud et région + national ; lignes avec `niveauDome`, `codeDome` |
| GET | `/api/v1/institution/skills-gap?competenceId=…` | `analytics:view_macro` + espace Institution activé | par région, masqué ; `competenceId` peut être **tout nœud DOME** (une branche agrège tout ce qu'elle contient) |
| GET | `/api/v1/institution/competences?niveau=1..5` | idem | nœuds d'un niveau (code + nom) pour les listes de choix ; sans niveau : les compétences |
| GET | `/api/v1/public/statistiques/skills-gap?niveau=1..3&parentId=…` | **public** | situation nationale par branche, famille ou sous-famille, masquée |

Les niveaux 4 et 5 ne sont pas publiés (400) : trop fins.

## Confidentialité

Seuil : **5 personnes distinctes** (`MasquageStatistique`). Une cellule de 1 à 4 personnes est masquée (offre,
demande et écart à `null`, `statutConfidentialite = MASQUE`), ainsi que la plus petite cellule visible non vide
(suppression complémentaire : sinon un total permettrait de retrouver la cellule masquée). Aucun identifiant de
citoyen n'est renvoyé.

Le portail public et l'espace Institution sont fermés (503) tant que `app.institution.enabled` et
`app.institution.confidentiality-reviewed` ne valent pas tous deux `true` (recette de confidentialité validée).
