-- ============================================================
-- Lot 6 — Traçabilité immuable et moteur de tests numériques (cahier des charges v2.0, §4.3)
-- ============================================================

-- Journal de validation (ValidationLog) : une ligne par changement d'état d'une compétence.
-- AJOUT SEUL : l'application n'en modifie ni n'en supprime jamais une ligne. En production, retirer aussi ces
-- droits au compte applicatif :  REVOKE UPDATE, DELETE ON malicompetences.validation_log FROM '<compte>'@'%';
CREATE TABLE validation_log (
  id char(36) NOT NULL,
  citoyen_competence_id char(36) NOT NULL,
  validation_id char(36) DEFAULT NULL,
  action varchar(30) NOT NULL,
  methode varchar(40) DEFAULT NULL,
  etat_avant varchar(30) DEFAULT NULL,
  etat_apres varchar(30) NOT NULL,
  auteur_id char(36) DEFAULT NULL,
  motif varchar(1000) DEFAULT NULL,
  cree_le datetime(6) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_validation_log_competence (citoyen_competence_id, cree_le),
  CONSTRAINT fk_validation_log_competence FOREIGN KEY (citoyen_competence_id) REFERENCES citoyen_competence (id),
  CONSTRAINT fk_validation_log_validation FOREIGN KEY (validation_id) REFERENCES validation (id),
  CONSTRAINT fk_validation_log_auteur FOREIGN KEY (auteur_id) REFERENCES utilisateur (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- QCM chronométrés tirés au hasard : durée et nombre de questions tirées dans la banque du test.
ALTER TABLE test_numerique
  ADD COLUMN duree_minutes int(11) NOT NULL DEFAULT 15,
  ADD COLUMN nombre_questions int(11) DEFAULT NULL;

-- Session de passage : questions tirées, échéance, issue. La correction ne porte que sur ces questions.
CREATE TABLE session_test (
  id char(36) NOT NULL,
  test_id char(36) NOT NULL,
  citoyen_id char(36) NOT NULL,
  questions text NOT NULL,
  statut varchar(20) NOT NULL,
  debut datetime NOT NULL,
  echeance datetime NOT NULL,
  terminee_le datetime DEFAULT NULL,
  resultat_id char(36) DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_session_test_citoyen (citoyen_id, test_id, debut),
  CONSTRAINT fk_session_test_test FOREIGN KEY (test_id) REFERENCES test_numerique (id),
  CONSTRAINT fk_session_test_citoyen FOREIGN KEY (citoyen_id) REFERENCES citoyen (id),
  CONSTRAINT fk_session_test_resultat FOREIGN KEY (resultat_id) REFERENCES resultat_test (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
