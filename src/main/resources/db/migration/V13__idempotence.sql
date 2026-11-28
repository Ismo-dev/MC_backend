-- ============================================================
-- Lot 12 — Idempotence des requêtes critiques (cahier des charges v2.0, §5)
-- ============================================================

-- Réponse d'une requête rejouée avec le même en-tête Idempotency-Key (24 h). statut_http NULL = en cours.
-- id = SHA-256 de (compte ou « anonyme ») + clé : une clé ne vaut que pour le compte qui l'a envoyée.
CREATE TABLE requete_idempotente (
  id char(64) NOT NULL,
  methode varchar(10) NOT NULL,
  chemin varchar(255) NOT NULL,
  empreinte char(64) NOT NULL,
  statut_http int(11) DEFAULT NULL,
  type_contenu varchar(100) DEFAULT NULL,
  reponse longtext DEFAULT NULL,
  cree_le datetime NOT NULL,
  PRIMARY KEY (id),
  KEY idx_requete_idempotente_date (cree_le)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
