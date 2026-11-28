-- ============================================================
-- Lot 5 — États stricts d'une compétence (cahier des charges v2.0, §4.2)
-- NON_VERIFIEE → EN_COURS → TESTEE / VALIDEE → REJETEE / A_REVALIDER
-- ============================================================

-- Correspondance avec les anciens états (sans effet sur une base neuve).
UPDATE citoyen_competence SET etat = 'NON_VERIFIEE' WHERE etat = 'DECLAREE';
UPDATE citoyen_competence SET etat = 'EN_COURS' WHERE etat = 'ATTESTEE';

-- Pratique actuelle déclarée avec la compétence (null = non précisée).
ALTER TABLE citoyen_competence ADD COLUMN pratique_actuelle tinyint(1) DEFAULT NULL;

-- Recherche quotidienne des validations échues.
CREATE INDEX idx_citoyen_competence_echeance ON citoyen_competence (etat, valide_jusqu_au);
