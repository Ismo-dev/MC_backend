-- ============================================================
-- Lot 8 — Recherche de proximité (cahier des charges v2.0, §4.4)
-- ============================================================

-- Option « Disponible pour prestations locales » : seuls ces talents apparaissent dans la recherche de proximité,
-- et l'activer vaut consentement à être contacté directement (décision D4).
ALTER TABLE citoyen ADD COLUMN prestations_locales tinyint(1) NOT NULL DEFAULT 0;
CREATE INDEX idx_citoyen_proximite ON citoyen (commune_id, prestations_locales);

-- Limite quotidienne des contacts consultés par un même compte.
CREATE INDEX idx_consultation_utilisateur_date ON consultation_profil (utilisateur_id, date_consultation);
