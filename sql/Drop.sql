-- =========================================================
-- DROP TRIGGERS (avant drop functions / tables)
-- =========================================================
DROP TRIGGER IF EXISTS tgr_voyage_after_insert_billets ON voyage;
DROP TRIGGER IF EXISTS tgr_vehicule_after_insert_places ON vehicule;

-- =========================================================
-- DROP FUNCTIONS
-- =========================================================
DROP FUNCTION IF EXISTS trg_voyage_after_insert_billets();
DROP FUNCTION IF EXISTS fn_generer_billets_voyage(INT);

DROP FUNCTION IF EXISTS trg_vehicule_after_insert_places();
DROP FUNCTION IF EXISTS fn_generer_places_vehicule(INT);

-- =========================================================
-- DROP TABLES (ordre dépendances)
-- =========================================================

-- dépend de billet / commande / paiement
DROP TABLE IF EXISTS statut_paiement;
DROP TABLE IF EXISTS paiement;

-- dépend de commande / billet
DROP TABLE IF EXISTS details_commande;

-- dépend de billet
DROP TABLE IF EXISTS bagage;
DROP TABLE IF EXISTS statut_billet;
DROP TABLE IF EXISTS billet;

-- dépend de voyage
DROP TABLE IF EXISTS statut_voyage;
DROP TABLE IF EXISTS voyage;

-- dépend de gare
DROP TABLE IF EXISTS tarif;
DROP TABLE IF EXISTS trajet;

-- dépend de ville
DROP TABLE IF EXISTS gare;

-- dépend de caracteristique / categorie
DROP TABLE IF EXISTS caracteristique_categorie;
DROP TABLE IF EXISTS caracteristique;

-- référentiels paiement/commande
DROP TABLE IF EXISTS regle_gestion;
DROP TABLE IF EXISTS paiement_statut;
DROP TABLE IF EXISTS commande;
DROP TABLE IF EXISTS methode_paiement;
DROP TABLE IF EXISTS client;

-- référentiels billet/voyage
DROP TABLE IF EXISTS billet_statut;
DROP TABLE IF EXISTS voyage_statut;

-- véhicules
DROP TABLE IF EXISTS vehicule_maintenance;
DROP TABLE IF EXISTS place;
DROP TABLE IF EXISTS statut_vehicule;
DROP TABLE IF EXISTS vehicule_statut;
DROP TABLE IF EXISTS historique_consommation;
DROP TABLE IF EXISTS vehicule;

-- référentiels communs
DROP TABLE IF EXISTS chauffeur;
DROP TABLE IF EXISTS ville;
DROP TABLE IF EXISTS unite;
DROP TABLE IF EXISTS categorie;
DROP TABLE IF EXISTS vehicule_modele;

-- admin
DROP TABLE IF EXISTS admin;

-- (Optionnel) si tu veux aussi supprimer les séquences auto-créées :
DO $$ DECLARE r RECORD;
BEGIN
  FOR r IN (SELECT sequence_name FROM information_schema.sequences WHERE sequence_schema='public') LOOP
    EXECUTE 'DROP SEQUENCE IF EXISTS ' || quote_ident(r.sequence_name) || ' CASCADE';
  END LOOP;
END $$;
