-- Le code de réinitialisation garde le contact sur lequel il a été envoyé.
-- Seul ce contact est marqué vérifié quand le code est saisi correctement
-- (avant : l'email pouvait être marqué vérifié alors que le code était parti par SMS).
ALTER TABLE reset_password_token
  ADD COLUMN canal varchar(20) NOT NULL DEFAULT 'TELEPHONE' AFTER code_hash;

-- Recherche des demandes récentes d'un compte (limite d'envois par jour).
CREATE INDEX idx_reset_token_utilisateur_date ON reset_password_token (utilisateur_id, date_creation);
