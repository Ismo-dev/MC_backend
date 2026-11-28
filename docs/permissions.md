# Permissions atomiques (cahier des charges v2.0, §3)

Chaque compte reçoit, à chaque requête, son rôle (`ROLE_…`) **et** ses permissions sous leur code officiel.
`GET /api/v1/auth/me` renvoie la liste `permissions` : c'est elle que le web et le mobile doivent utiliser pour
afficher ou masquer un écran (et non plus le rôle).

## Permissions d'un compte

Permissions effectives = **socle du profil** ∪ **permissions découlant des données** ∪ **délégations en vigueur**.

| Profil | Socle |
|---|---|
| Citoyen, administrateur de centre | `profile:manage_own`, `talent:search_proximity` |
| Évaluateur | socle citoyen + `skill:evaluate` |
| Organisation (entreprise, ministère, collectivité…) | `need:create_manage`, `talent:search_proximity` |
| Institution (ONEF, décideurs, PTF) | `analytics:view_macro` |
| Agent de terrain | `agent:assisted_signup` |
| Admin | tout sauf `profile:manage_own`, `cohort:bulk_import`, `opportunity:publish` |
| SuperAdmin | tout sauf `profile:manage_own`, `cohort:bulk_import` |

Découle des données : `skill:evaluate` pour tout citoyen désigné évaluateur actif dans un centre
(restreint aux compétences et méthodes de son habilitation).

## Délégation (`system:accredit_org`)

| Méthode | Adresse | Rôle |
|---|---|---|
| GET | `/api/v1/admin/permissions` | Catalogue des 10 permissions et celles qui sont délégables |
| GET | `/api/v1/admin/utilisateurs/{id}/permissions` | Permissions en vigueur + historique des délégations |
| POST | `/api/v1/admin/utilisateurs/{id}/permissions` | Déléguer : `{"permission":"cohort:bulk_import","organisationId":"…","motif":"…"}` |
| DELETE | `/api/v1/admin/permissions-accordees/{delegationId}` | Révoquer (l'historique est conservé) |

Règles :
- `profile:manage_own`, `need:create_manage`, `skill:evaluate` découlent du profil : **non délégables**.
- `system:accredit_org` n'est déléguée ou révoquée que par un **SuperAdmin**.
- `cohort:bulk_import` exige le rattachement à une **organisation accréditée** (statut APPROUVEE), accordé au compte
  de cette organisation.
- Une délégation rattachée à une organisation suspendue ou à un centre inactif ne donne plus aucun droit.
- Une délégation ou une révocation s'applique **dès la requête suivante**, sans reconnexion.
- `opportunity:publish` déléguée à un partenaire : il ne gère que **ses** annonces et leurs candidatures.

## Endpoints gardés par une permission

| Permission | Endpoints |
|---|---|
| `profile:manage_own` | `/citoyens/me/**`, compétences/expériences/portfolio/preuves du citoyen, contestations, préférences, candidatures, réponse aux mises en relation |
| `talent:search_proximity` | `/talents/recherche`, `/talents/{id}` (aussi ouvert à `need:create_manage`) |
| `need:create_manage` | `/besoins/**`, `/suivi-talents/**`, `/matching/**`, cartes des talents, annulation de mise en relation |
| `skill:evaluate` | `/citoyen-competences/{id}/validations/**`, `/evaluateur/demandes`, décision d'évaluation |
| `test:manage_bank` | `/admin/tests-numeriques/**` |
| `opportunity:publish` | `/opportunites/gestion/**`, création/modification/suppression d'opportunités, candidatures d'une annonce |
| `analytics:view_macro` | `/institution/**`, `/indicateurs/skills-gap`, `/territoires/indicateurs`, `/territoires` |
| `agent:assisted_signup` | `/agent/inscriptions` |
| `system:accredit_org` | statut des organisations, vérification de leurs documents, création et agrément des centres, délégation des permissions |
| `cohort:bulk_import` | `/cohortes/import`, `/cohortes`, `/cohortes/{id}/membres`, `/cohortes/modele.csv` (voir `docs/cohortes.md`) |
