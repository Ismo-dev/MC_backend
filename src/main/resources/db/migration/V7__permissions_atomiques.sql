-- ============================================================
-- Lot 1 — Gouvernance par permissions atomiques (cahier des charges v2.0, §3)
-- ============================================================

-- Catalogue des 10 permissions du document de cadrage (référentiel fixe).
CREATE TABLE permission (
  code varchar(40) NOT NULL,
  libelle varchar(150) NOT NULL,
  description varchar(500) NOT NULL,
  PRIMARY KEY (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO permission (code, libelle, description) VALUES
('profile:manage_own',      'Gérer son Passeport Compétences', 'Gérer son Passeport Compétences, déclarer ses compétences et soumettre des preuves.'),
('talent:search_proximity', 'Recherche de proximité',          'Rechercher un professionnel vérifié dans sa commune/quartier pour un besoin immédiat.'),
('cohort:bulk_import',      'Import par cohortes',             'Importer en masse (CSV/Excel) des travailleurs/apprenants formés et leur attribuer un statut Certifié par Organisation.'),
('need:create_manage',      'Besoins d''expertise',            'Créer un besoin d''expertise, consulter les scores de matching et suivre les talents retenus.'),
('skill:evaluate',          'Évaluer une compétence',          'Examiner une preuve et valider/rejeter une compétence (restreint à une compétence et une méthode autorisées).'),
('test:manage_bank',        'Banque de QCM',                   'Créer et publier des QCM d''auto-évaluation rattachés aux nœuds DOME (Niveaux 4-5).'),
('opportunity:publish',     'Publier des opportunités',        'Créer, publier et archiver des annonces (formations, bourses, appels à projets).'),
('analytics:view_macro',    'Indicateurs macro',               'Accéder à la carte décisionnelle complète et aux indicateurs Skills-Gap agrégés.'),
('agent:assisted_signup',   'Enrôlement assisté',              'Enrôler un citoyen sur le terrain avec traçabilité et validation par code WhatsApp/SMS.'),
('system:accredit_org',     'Accréditation',                   'Accréditer une organisation ou un centre et lui déléguer des permissions.');

-- Permissions accordées explicitement à un compte, éventuellement rattachées à une Organisation ou un Centre.
-- Une révocation ne supprime rien : elle date la fin du droit (historique conservé).
CREATE TABLE permission_accordee (
  id char(36) NOT NULL,
  utilisateur_id char(36) NOT NULL,
  permission_code varchar(40) NOT NULL,
  organisation_id char(36) DEFAULT NULL,
  centre_id char(36) DEFAULT NULL,
  motif varchar(500) DEFAULT NULL,
  accordee_par_id char(36) NOT NULL,
  accordee_le datetime NOT NULL,
  revoquee_par_id char(36) DEFAULT NULL,
  revoquee_le datetime DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_permission_accordee_utilisateur (utilisateur_id, revoquee_le),
  CONSTRAINT fk_permission_accordee_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur (id),
  CONSTRAINT fk_permission_accordee_code FOREIGN KEY (permission_code) REFERENCES permission (code),
  CONSTRAINT fk_permission_accordee_organisation FOREIGN KEY (organisation_id) REFERENCES organisation (id),
  CONSTRAINT fk_permission_accordee_centre FOREIGN KEY (centre_id) REFERENCES centre (id),
  CONSTRAINT fk_permission_accordee_par FOREIGN KEY (accordee_par_id) REFERENCES utilisateur (id),
  CONSTRAINT fk_permission_revoquee_par FOREIGN KEY (revoquee_par_id) REFERENCES utilisateur (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- opportunity:publish peut être délégué à des partenaires : chacun ne gère que ses propres annonces.
ALTER TABLE opportunite
  ADD COLUMN publiee_par_id char(36) DEFAULT NULL,
  ADD CONSTRAINT fk_opportunite_publiee_par FOREIGN KEY (publiee_par_id) REFERENCES utilisateur (id);
