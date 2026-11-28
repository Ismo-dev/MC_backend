-- ============================================================
-- Lot 2 — Référentiel DOME à 5 niveaux (cahier des charges v2.0, §2.1), version PROVISOIRE (décision D1)
-- ============================================================
-- Une table unique auto-référencée remplace secteur_activite / metier / competence :
--   1 grand domaine · 2 domaine · 3 famille professionnelle · 4 appellation métier · 5 compétence opérationnelle.
-- Conversion provisoire, en attendant le fichier officiel de l'ANPE :
--   secteur  → niveau 1 (nouvel id) + niveau 2 (id du secteur conservé)
--   métier   → niveau 3 (nouvel id) + niveau 4 (id du métier conservé)
--   compétence → niveau 5 (id conservé)
-- Les identifiants conservés gardent valides toutes les références existantes (compétences déclarées, besoins,
-- tests, centres, habilitations, cohortes, opportunités, indicateurs).

CREATE TABLE dome_node (
  id char(36) NOT NULL,
  parent_id char(36) DEFAULT NULL,
  niveau int(11) NOT NULL,
  code varchar(32) DEFAULT NULL,
  nom varchar(200) NOT NULL,
  description text DEFAULT NULL,
  parcours_possibles varchar(30) DEFAULT NULL,
  actif tinyint(1) NOT NULL DEFAULT 1,
  origine_id char(36) DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_dome_code (code),
  UNIQUE KEY uk_dome_parent_nom (parent_id, nom),
  KEY idx_dome_niveau_nom (niveau, nom),
  CONSTRAINT fk_dome_parent FOREIGN KEY (parent_id) REFERENCES dome_node (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO dome_node (id, parent_id, niveau, nom, description, origine_id)
SELECT UUID(), NULL, 1, s.nom, s.description, s.id FROM secteur_activite s;

INSERT INTO dome_node (id, parent_id, niveau, nom, description)
SELECT s.id, n1.id, 2, s.nom, s.description
FROM secteur_activite s JOIN dome_node n1 ON n1.origine_id = s.id AND n1.niveau = 1;

INSERT INTO dome_node (id, parent_id, niveau, nom, description, origine_id)
SELECT UUID(), m.secteur_activite_id, 3, m.nom, m.description, m.id FROM metier m;

INSERT INTO dome_node (id, parent_id, niveau, nom, description, parcours_possibles)
SELECT m.id, n3.id, 4, m.nom, m.description, 'FORMEL,INFORMEL'
FROM metier m JOIN dome_node n3 ON n3.origine_id = m.id AND n3.niveau = 3;

INSERT INTO dome_node (id, parent_id, niveau, nom, description, parcours_possibles)
SELECT c.id, c.metier_id, 5, c.nom, c.description, c.parcours_possibles FROM competence c;

ALTER TABLE dome_node DROP COLUMN origine_id;

-- Les références visent désormais le référentiel DOME.
ALTER TABLE competence_modalite DROP FOREIGN KEY fk_competence_modalite_competence,
  ADD CONSTRAINT fk_competence_modalite_dome FOREIGN KEY (competence_id) REFERENCES dome_node (id) ON DELETE CASCADE;
ALTER TABLE citoyen_competence DROP FOREIGN KEY fk_citoyen_competence_competence,
  ADD CONSTRAINT fk_citoyen_competence_dome FOREIGN KEY (competence_id) REFERENCES dome_node (id);
ALTER TABLE besoin_competence DROP FOREIGN KEY fk_besoin_competence_competence,
  ADD CONSTRAINT fk_besoin_competence_dome FOREIGN KEY (competence_id) REFERENCES dome_node (id);
ALTER TABLE centre_competence DROP FOREIGN KEY fk_centre_competence_competence,
  ADD CONSTRAINT fk_centre_competence_dome FOREIGN KEY (competence_id) REFERENCES dome_node (id);
ALTER TABLE evaluateur_habilitation DROP FOREIGN KEY fk_habilitation_competence,
  ADD CONSTRAINT fk_habilitation_dome FOREIGN KEY (competence_id) REFERENCES dome_node (id);
ALTER TABLE test_numerique DROP FOREIGN KEY fk_test_numerique_competence,
  ADD CONSTRAINT fk_test_numerique_dome FOREIGN KEY (competence_id) REFERENCES dome_node (id);
ALTER TABLE indicateur_skills_gap DROP FOREIGN KEY fk_skills_gap_competence,
  ADD CONSTRAINT fk_skills_gap_dome FOREIGN KEY (competence_id) REFERENCES dome_node (id);
ALTER TABLE cohorte DROP FOREIGN KEY fk_cohorte_competence,
  ADD CONSTRAINT fk_cohorte_dome FOREIGN KEY (competence_id) REFERENCES dome_node (id);
ALTER TABLE opportunite DROP FOREIGN KEY fk_opportunite_secteur,
  ADD CONSTRAINT fk_opportunite_dome FOREIGN KEY (secteur_activite_id) REFERENCES dome_node (id);

DROP TABLE competence;
DROP TABLE metier;
DROP TABLE secteur_activite;
