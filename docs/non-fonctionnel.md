# Exigences non fonctionnelles — cahier des charges v2.0, §5 (et opportunités, §4.6)

## Justificatifs : URL signées temporaires

Preuves, médias de réalisation, photos et justificatifs d'organisation ne sont **servis que par des liens signés**
(HMAC, 10 minutes par défaut) :

- `GET /api/v1/portfolio-medias/{fichier}/lien-signe` → `{"url":"/api/v1/medias-signes/…?expire=…&signature=…","expireLe":…}`
  (propriétaire, évaluateur chargé d'une demande sur cette preuve, administration).
- Les anciennes adresses `GET /api/v1/portfolio-medias/{fichier}` et
  `GET /api/v1/organisations/documents/{id}/fichier` contrôlent l'accès puis **redirigent (302)** vers un lien signé.
- `GET /api/v1/medias-signes/…` et `/api/v1/documents-signes/…` ne demandent pas de session : la signature vaut
  autorisation. Lien falsifié ou expiré → 404.

Production : `MEDIA_SIGNATURE_SECRET` (32 caractères au moins) obligatoire ; `MEDIA_LIEN_VALIDITE_MINUTES` (10).

## Sobriété « Low-Data »

- **Images ≤ 300 Ko** (`MEDIA_IMAGE_MAX_KO`) : au-delà, 413. Le mobile compresse en WebP avant l'envoi.
- **Référentiel hors-ligne** : régions, communes, cercles, compétences, secteurs, métiers et catégories
  d'opportunités portent `Cache-Control: public, max-age=86400, must-revalidate` et un `ETag`. Le mobile garde sa
  copie et la revalide avec `If-None-Match` : 304 sans corps tant que rien n'a changé.

## Idempotence

Toute requête POST/PUT/PATCH/DELETE peut porter `Idempotency-Key: <uuid>` (une clé par action de l'utilisateur, la
même lors d'un renvoi après coupure réseau) :

| Cas | Réponse |
|---|---|
| Premier envoi | exécuté normalement |
| Renvoi, même clé, même requête | réponse mémorisée, en-tête `Idempotent-Replayed: true`, rien n'est exécuté de nouveau |
| Même clé, autre requête | 422 |
| Même clé pendant que la première est en cours | 409 |
| Première réponse en erreur | non mémorisée : le renvoi est exécuté |

Réponses gardées 24 h ; une clé ne vaut que pour le compte qui l'a envoyée. Sans l'en-tête, rien ne change.

## Données personnelles (APDP)

- `GET /api/v1/citoyens/me/donnees` : export JSON de tout ce que la plateforme détient sur le citoyen (compte,
  profil, compétences, historique des validations, expériences, preuves, portfolio, candidatures, demandes de mise
  en relation reçues, consultations de son profil, notifications, permissions).
- `DELETE /api/v1/citoyens/me` `{"motDePasse":"…"}` → 204 : effacement définitif par **anonymisation** (fichiers
  effacés, identité et contacts remplacés, textes libres supprimés, sessions coupées, compte fermé). Les compétences
  restent, anonymes, pour les statistiques ; le numéro redevient libre.

## Opportunités (§4.6)

- Ciblage par **secteur** (`secteurId`, facultatif) en plus de la région/commune.
- `GET /api/v1/opportunites?regionId=&secteurId=&type=` : filtres facultatifs ; les annonces nationales ou tous
  secteurs restent dans les résultats.
- « Pour moi » ne propose plus les annonces ciblées sur un secteur où le citoyen n'a aucune compétence.
- Alertes : localité ∩ secteur ; sans localité, tout le secteur au Mali ; comptes actifs seulement.
- **Archivage automatique** chaque nuit des annonces publiées expirées (`OPPORTUNITES_ARCHIVAGE_CRON`).
