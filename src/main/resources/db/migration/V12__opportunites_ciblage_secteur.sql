-- ============================================================
-- Lot 10 — Opportunités ciblées par région ET secteur, archivage automatique (cahier des charges v2.0, §4.6)
-- ============================================================

-- Secteur visé (facultatif : vide = tous les secteurs). Passera au nœud DOME de niveau 1-2 avec le lot 2.
ALTER TABLE opportunite
  ADD COLUMN secteur_activite_id char(36) DEFAULT NULL,
  ADD CONSTRAINT fk_opportunite_secteur FOREIGN KEY (secteur_activite_id) REFERENCES secteur_activite (id);

-- Recherche quotidienne des annonces publiées arrivées à expiration (archivage automatique).
CREATE INDEX idx_opportunite_expiration ON opportunite (statut, date_expiration);
