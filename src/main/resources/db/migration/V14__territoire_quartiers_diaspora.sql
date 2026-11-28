-- ============================================================
-- Lot 3 — Découpage territorial et diaspora (cahier des charges v2.0, §2.2)
-- ============================================================

-- La table des régions, du District de Bamako et des cercles s'appelle « territoire » : le champ « niveau »
-- (REGION, DISTRICT, CERCLE) distingue les trois. Les clés étrangères qui la visent suivent le renommage.
RENAME TABLE region TO territoire;

-- Quartiers et villages, dernier niveau sous la commune. Référentiel tenu par l'administration ; un citoyen peut
-- proposer le sien (PROPOSE), validé ou refusé par l'administration.
CREATE TABLE quartier_village (
  id char(36) NOT NULL,
  commune_id char(36) NOT NULL,
  nom varchar(150) NOT NULL,
  type varchar(20) NOT NULL,
  statut varchar(20) NOT NULL,
  propose_par_id char(36) DEFAULT NULL,
  cree_le datetime NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_quartier_commune_nom (commune_id, nom),
  KEY idx_quartier_statut (statut, cree_le),
  CONSTRAINT fk_quartier_commune FOREIGN KEY (commune_id) REFERENCES commune (id),
  CONSTRAINT fk_quartier_propose_par FOREIGN KEY (propose_par_id) REFERENCES utilisateur (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Citoyen : quartier/village ; diaspora (pays de résidence ISO 3166 alpha-2, région d'origine et d'intervention).
ALTER TABLE citoyen
  ADD COLUMN quartier_village_id char(36) DEFAULT NULL,
  ADD COLUMN pays_residence char(2) DEFAULT NULL,
  ADD COLUMN territoire_origine_id char(36) DEFAULT NULL,
  ADD COLUMN territoire_intervention_id char(36) DEFAULT NULL,
  ADD CONSTRAINT fk_citoyen_quartier FOREIGN KEY (quartier_village_id) REFERENCES quartier_village (id),
  ADD CONSTRAINT fk_citoyen_territoire_origine FOREIGN KEY (territoire_origine_id) REFERENCES territoire (id),
  ADD CONSTRAINT fk_citoyen_territoire_intervention FOREIGN KEY (territoire_intervention_id) REFERENCES territoire (id);

CREATE INDEX idx_citoyen_pays_residence ON citoyen (pays_residence);
