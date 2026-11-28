# Migrations de base de données (Flyway)

| Fichier | Contenu |
|---|---|
| `V1__schema_initial.sql` | Tout le schéma (43 tables), dans l'ordre des dépendances |
| `V2__referentiel_territoires.sql` | Régions et communes |
| `V3__referentiel_competences.sql` | Secteurs, métiers, compétences |
| `V4__referentiel_tests_numeriques.sql` | Tests, questions, propositions |
| `V5__referentiel_categories_opportunites.sql` | Catégories d'opportunités |
| `V6__canal_code_reinitialisation.sql` | Canal d'envoi du code « mot de passe oublié » + index des demandes récentes |
| `V7__permissions_atomiques.sql` | Catalogue des 10 permissions (v2.0 §3), délégations `permission_accordee`, auteur des opportunités |
| `V8__etats_competence.sql` | États stricts d'une compétence (v2.0 §4.2), pratique actuelle, index des échéances |
| `V9__journal_validation_et_sessions_qcm.sql` | Journal de validation immuable `validation_log`, QCM chronométrés (`session_test`, durée, nombre de questions) |
| `V10__messagerie_et_consentement.sql` | File de messages `message_sortant` (WhatsApp-first, anti-ban), codes de consentement de l'enrôlement assisté |
| `V11__cohortes.sql` | Cohortes certifiées (`cohorte`, `cohorte_membre`) de l'import en masse |
| `V12__opportunites_ciblage_secteur.sql` | Opportunités ciblées par secteur, index de l'archivage automatique |
| `V13__idempotence.sql` | Réponses mémorisées des requêtes envoyées avec `Idempotency-Key` |
| `V14__territoire_quartiers_diaspora.sql` | Table `region` renommée `territoire` ; quartiers et villages ; diaspora du citoyen |
| `V15__referentiel_dome.sql` | Référentiel DOME à 5 niveaux (`dome_node`), conversion **provisoire** de secteur/métier/compétence, références redirigées |
| `V16__recherche_proximite.sql` | Option « Disponible pour prestations locales » du citoyen, index du journal des consultations (recherche de proximité) |
| `V17__dome_reel_anpe.sql` | DOME aligné sur l'ANPE : 26 branches NAEMA codées, référentiel provisoire rattaché aux branches, secteur des opportunités = branche, table `fiche_metier`, exemple 12020105 LOGISTICIEN |
| `db/dev-data/V100__donnees_demonstration.sql` | Opportunités et indicateurs d'exemple (profil `dev` seulement) |

## Règles

- **Base neuve obligatoire** : l'historique a été remplacé. Supprimer l'ancienne base avant le premier démarrage.
- **Ne jamais modifier un fichier déjà appliqué** (Flyway contrôle les empreintes). Toute évolution = un nouveau fichier
  `V6__description.sql`, `V7__…`, dans l'ordre.
- Une migration = une intention (ajout de table, de colonne, de données de référence…).
- Les données de démonstration restent hors de `db/migration` : elles ne doivent jamais partir en production.
- `ddl-auto: validate` : Hibernate vérifie que les entités correspondent au schéma. Une entité modifiée sans migration
  empêche le démarrage.

## Démarrage

```bash
# production / base propre (DB_URL, DB_USERNAME, DB_PASSWORD obligatoires ; root/root refusé)
java -jar app.jar --spring.profiles.active=prod,mysql

# développement avec données de démonstration
java -jar app.jar --spring.profiles.active=dev,mysql
```

Les identifiants des données de référence sont fixes : ils sont identiques dans tous les environnements.

## Tests

`./mvnw clean test` n'exige aucun serveur : le profil `test` utilise H2 en mémoire (schéma créé par Hibernate,
Flyway désactivé). Les fichiers SQL ci-dessus ne sont donc **pas** exécutés par les tests : après toute nouvelle
migration, démarrer une fois l'application sur MariaDB/MySQL pour la valider.

## Journal de validation : droits du compte applicatif

`validation_log` ne doit jamais être modifiée ni vidée (v2.0 §4.3). L'application n'en a pas les moyens ; en
production, retirer aussi ces droits au compte de la base :

```sql
REVOKE UPDATE, DELETE ON malicompetences.validation_log FROM '<compte_applicatif>'@'%';
```

## Validation sur une vraie base

Le 24/11/2026, les migrations V1 à V15 et V100 ont été appliquées sur MariaDB 11 (conteneur jetable) et l'application
a démarré avec `ddl-auto: validate` : schéma et entités concordent. Conversion DOME vérifiée : 8 secteurs → 8 nœuds
de niveau 1 + 8 de niveau 2, 25 métiers → 25 de niveau 3 + 25 de niveau 4, 75 compétences → 75 de niveau 5, aucun
orphelin, aucun parent de mauvais niveau.

Le 25/11/2026, V16 et V17 ont été appliquées sur la même base (profil `dev` : `out-of-order` activé, car V100 y était
déjà passée) et l'application a redémarré en `validate` : 26 branches codées, ancien référentiel rattaché sous 8
d'entre elles, aucun orphelin.

Rejouer cette vérification :

```bash
podman run -d --rm --name mc-mariadb-test -e MARIADB_ROOT_PASSWORD=root -e MARIADB_DATABASE=malicompetences \
  -p 127.0.0.1:3307:3306 docker.io/library/mariadb:11
./mvnw clean package -DskipTests
DB_URL='jdbc:mariadb://127.0.0.1:3307/malicompetences' DB_USERNAME=root DB_PASSWORD=root \
  java -jar target/backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev,maria --server.port=18080
```
