-- ============================================================
-- Lot 4 — Messagerie découplée WhatsApp-first et enrôlement assisté par code (cahier des charges v2.0, §4.1)
-- ============================================================

-- File d'attente des messages sortants (codes OTP, alertes critiques). Écrite dans la transaction métier,
-- vidée par l'envoi asynchrone à débit limité (anti-ban). Le texte est effacé dès l'envoi ou l'expiration.
CREATE TABLE message_sortant (
  id char(36) NOT NULL,
  type_destinataire varchar(20) NOT NULL,
  destinataire varchar(255) NOT NULL,
  contenu varchar(1000) DEFAULT NULL,
  objet varchar(40) NOT NULL,
  statut varchar(20) NOT NULL,
  tentatives int(11) NOT NULL DEFAULT 0,
  prochaine_tentative_le datetime NOT NULL,
  expire_le datetime DEFAULT NULL,
  canal_utilise varchar(20) DEFAULT NULL,
  derniere_erreur varchar(500) DEFAULT NULL,
  cree_le datetime NOT NULL,
  envoye_le datetime DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_message_sortant_file (statut, prochaine_tentative_le),
  KEY idx_message_sortant_envoi (statut, envoye_le)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Code de consentement d'un enrôlement assisté : reçu par le citoyen, saisi par l'agent ; active le compte.
CREATE TABLE code_consentement (
  id char(36) NOT NULL,
  utilisateur_id char(36) NOT NULL,
  agent_id char(36) NOT NULL,
  code_hash varchar(100) NOT NULL,
  expire_le datetime NOT NULL,
  tentatives int(11) NOT NULL DEFAULT 0,
  utilise_le datetime DEFAULT NULL,
  cree_le datetime NOT NULL,
  PRIMARY KEY (id),
  KEY idx_code_consentement_utilisateur (utilisateur_id, cree_le),
  CONSTRAINT fk_code_consentement_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur (id),
  CONSTRAINT fk_code_consentement_agent FOREIGN KEY (agent_id) REFERENCES utilisateur (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
