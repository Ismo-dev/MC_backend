-- ============================================================
-- Lot 7 — Enrôlement par cohortes certifiées (cahier des charges v2.0, §3 cohort:bulk_import et §4.3)
-- ============================================================

-- Cohorte : groupe de travailleurs/apprenants formés et certifiés par une organisation accréditée pour UNE compétence.
CREATE TABLE cohorte (
  id char(36) NOT NULL,
  organisation_id char(36) NOT NULL,
  competence_id char(36) NOT NULL,
  intitule varchar(200) NOT NULL,
  niveau varchar(30) NOT NULL,
  date_formation date DEFAULT NULL,
  date_expiration date DEFAULT NULL,
  importee_par_id char(36) NOT NULL,
  importee_le datetime NOT NULL,
  nombre_lignes int(11) NOT NULL,
  nombre_importes int(11) NOT NULL,
  nombre_nouveaux_comptes int(11) NOT NULL,
  nombre_erreurs int(11) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_cohorte_organisation (organisation_id, importee_le),
  CONSTRAINT fk_cohorte_organisation FOREIGN KEY (organisation_id) REFERENCES organisation (id),
  CONSTRAINT fk_cohorte_competence FOREIGN KEY (competence_id) REFERENCES competence (id),
  CONSTRAINT fk_cohorte_importee_par FOREIGN KEY (importee_par_id) REFERENCES utilisateur (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Membre certifié : la validation créée pour lui et la ligne d'origine du fichier.
CREATE TABLE cohorte_membre (
  id char(36) NOT NULL,
  cohorte_id char(36) NOT NULL,
  citoyen_id char(36) NOT NULL,
  citoyen_competence_id char(36) NOT NULL,
  validation_id char(36) NOT NULL,
  ligne int(11) NOT NULL,
  nouveau_compte tinyint(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_cohorte_membre (cohorte_id, citoyen_id),
  CONSTRAINT fk_cohorte_membre_cohorte FOREIGN KEY (cohorte_id) REFERENCES cohorte (id),
  CONSTRAINT fk_cohorte_membre_citoyen FOREIGN KEY (citoyen_id) REFERENCES citoyen (id),
  CONSTRAINT fk_cohorte_membre_competence FOREIGN KEY (citoyen_competence_id) REFERENCES citoyen_competence (id),
  CONSTRAINT fk_cohorte_membre_validation FOREIGN KEY (validation_id) REFERENCES validation (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
