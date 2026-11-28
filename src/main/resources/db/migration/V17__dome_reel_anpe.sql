-- ============================================================
-- Décision D1 — Référentiel DOME aligné sur le DOME réel de l'ANPE (note de présentation, mai 2026 ; domeanpe.ml)
-- ============================================================
-- Niveaux : 1 branche d'activités (NAEMA révisée, code 2 chiffres) · 2 famille professionnelle (4) ·
-- 3 sous-famille professionnelle (6) · 4 métier / emploi (8, avec sa fiche) · 5 compétence opérationnelle
-- (code du métier suivi de « -NN »). Le fichier officiel s'importe ensuite par POST /api/v1/admin/dome/import.

-- 1. Fiche emploi / métier (rubriques de la note §3.4 et du portail domeanpe.ml), une par métier (niveau 4).
CREATE TABLE fiche_metier (
  metier_id char(36) NOT NULL,
  code_roame varchar(20) DEFAULT NULL,
  differentes_appellations text DEFAULT NULL,
  a_ne_pas_confondre text DEFAULT NULL,
  definition text DEFAULT NULL,
  conditions_generales_exercice text DEFAULT NULL,
  conditions_acces_metier text DEFAULT NULL,
  savoir text DEFAULT NULL,
  taches_principales text DEFAULT NULL,
  competences_associees text DEFAULT NULL,
  capacites_liees_emploi text DEFAULT NULL,
  activites_specifiques text DEFAULT NULL,
  lieux_exercice text DEFAULT NULL,
  conditions_particulieres_travail text DEFAULT NULL,
  moyens_exercice text DEFAULT NULL,
  publiee tinyint(1) NOT NULL DEFAULT 0,
  modifiee_le datetime NOT NULL,
  PRIMARY KEY (metier_id),
  CONSTRAINT fk_fiche_metier_dome FOREIGN KEY (metier_id) REFERENCES dome_node (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. Les 26 branches d'activités de la NAEMA révisée (niveau 1, codes officiels).
INSERT INTO dome_node (id, parent_id, niveau, code, nom, actif) VALUES
  (UUID(), NULL, 1, '01', 'AGRICULTURE', 1),
  (UUID(), NULL, 1, '02', 'SYLVICULTURE', 1),
  (UUID(), NULL, 1, '03', 'PÊCHE', 1),
  (UUID(), NULL, 1, '04', 'ACTIVITÉS EXTRACTIVES', 1),
  (UUID(), NULL, 1, '05', 'ACTIVITÉS DE FABRICATION', 1),
  (UUID(), NULL, 1, '06', 'PRODUCTION ET DISTRIBUTION D''ÉLECTRICITÉ ET DE GAZ', 1),
  (UUID(), NULL, 1, '07', 'PRODUCTION ET DISTRIBUTION D''EAU, ASSAINISSEMENT, TRAITEMENT DES DÉCHETS ET DÉPOLLUTION', 1),
  (UUID(), NULL, 1, '08', 'CONSTRUCTION', 1),
  (UUID(), NULL, 1, '09', 'COMMERCE ET RÉPARATION', 1),
  (UUID(), NULL, 1, '10', 'COMMERCE DE GROS', 1),
  (UUID(), NULL, 1, '11', 'COMMERCE DE DÉTAIL', 1),
  (UUID(), NULL, 1, '12', 'TRANSPORTS', 1),
  (UUID(), NULL, 1, '13', 'ENTREPOSAGE', 1),
  (UUID(), NULL, 1, '14', 'HÉBERGEMENT ET RESTAURATION', 1),
  (UUID(), NULL, 1, '15', 'INFORMATION ET COMMUNICATION', 1),
  (UUID(), NULL, 1, '16', 'ACTIVITÉS FINANCIÈRES ET D''ASSURANCE', 1),
  (UUID(), NULL, 1, '17', 'ACTIVITÉS IMMOBILIÈRES', 1),
  (UUID(), NULL, 1, '18', 'ACTIVITÉS SPÉCIALISÉES, SCIENTIFIQUES ET TECHNIQUES', 1),
  (UUID(), NULL, 1, '19', 'ACTIVITÉS DE SERVICES DE SOUTIEN ET DE BUREAU', 1),
  (UUID(), NULL, 1, '20', 'ACTIVITÉS D''ADMINISTRATION PUBLIQUE', 1),
  (UUID(), NULL, 1, '21', 'ENSEIGNEMENT', 1),
  (UUID(), NULL, 1, '22', 'ACTIVITÉS POUR LA SANTÉ HUMAINE ET L''ACTION SOCIALE', 1),
  (UUID(), NULL, 1, '23', 'ACTIVITÉS ARTISTIQUES, SPORTIVES ET RÉCRÉATIVES', 1),
  (UUID(), NULL, 1, '24', 'AUTRES ACTIVITÉS DE SERVICES N.C.A.', 1),
  (UUID(), NULL, 1, '25', 'ACTIVITÉS SPÉCIALES DES MÉNAGES', 1),
  (UUID(), NULL, 1, '26', 'ACTIVITÉS DES ORGANISATIONS EXTRATERRITORIALES', 1);

-- 3. Le référentiel provisoire (V15) passe sous les branches officielles : ses anciens « domaines » (niveau 2)
--    deviennent des familles professionnelles provisoires (sans code) rattachées à la branche correspondante.
UPDATE dome_node n2
  JOIN dome_node n1 ON n2.parent_id = n1.id AND n1.niveau = 1 AND n1.code IS NULL
  JOIN dome_node b ON b.niveau = 1 AND b.code = CASE n1.nom
      WHEN 'Agriculture et élevage' THEN '01'
      WHEN 'Artisanat et métiers manuels' THEN '05'
      WHEN 'Bâtiment et travaux publics' THEN '08'
      WHEN 'Commerce et services' THEN '11'
      WHEN 'Énergie et électricité' THEN '06'
      WHEN 'Logistique et transport' THEN '12'
      WHEN 'Mécanique et automobile' THEN '09'
      WHEN 'Numérique et télécoms' THEN '15'
      ELSE '24' END
SET n2.parent_id = b.id
WHERE n2.niveau = 2;

-- 4. Le « secteur » visé par une opportunité est désormais la branche (niveau 1).
UPDATE opportunite o
  JOIN dome_node n2 ON o.secteur_activite_id = n2.id AND n2.niveau = 2
SET o.secteur_activite_id = n2.parent_id;

-- 5. Les grands domaines provisoires, désormais vides, disparaissent.
DELETE n1 FROM dome_node n1
  LEFT JOIN dome_node enfant ON enfant.parent_id = n1.id
WHERE n1.niveau = 1 AND n1.code IS NULL AND enfant.id IS NULL;

-- 6. Exemple officiel de la note (§6) : 12 > 1202 > 120201 > 12020105 LOGISTICIEN.
INSERT INTO dome_node (id, parent_id, niveau, code, nom, actif)
SELECT UUID(), b.id, 2, '1202', 'TRANSPORTS ROUTIERS', 1 FROM dome_node b WHERE b.code = '12';
INSERT INTO dome_node (id, parent_id, niveau, code, nom, actif)
SELECT UUID(), f.id, 3, '120201', 'TRANSPORTS ROUTIERS DE PASSAGERS', 1 FROM dome_node f WHERE f.code = '1202';
INSERT INTO dome_node (id, parent_id, niveau, code, nom, actif, parcours_possibles)
SELECT UUID(), sf.id, 4, '12020105', 'LOGISTICIEN', 1, 'FORMEL,INFORMEL' FROM dome_node sf WHERE sf.code = '120201';
