-- =========================================
-- DROP / CREATE DATABASE
-- =========================================
-- ⚠️ Vous devez être connecté à une autre base que "taxi_brousse"
DROP DATABASE IF EXISTS taxi_brousse3;
CREATE DATABASE taxi_brousse3
    WITH ENCODING 'UTF8'
    LC_COLLATE='C'
    LC_CTYPE='C'
    TEMPLATE=template0;

\c taxi_brousse3

-- =========================================
-- TABLES
-- (Assuming basic structure exists, FK/PK constraints must match)
-- =========================================
-- Pour simplifier, j'assume que toutes les tables ont été créées correctement
-- (admin, vehicule_modele, categorie, unite, vehicule, historique_consommation, vehicule_statut, 
-- caracteristique, caracteristique_categorie, ville, gare, trajet, chauffeur, client, 
-- methode_paiement, paiement_statut, regle_gestion, voyage_statut, billet_statut, voyage, tarif, place, billet)

-- =========================================
-- INSERT DATA FIXE
-- =========================================
-- ADMIN / VEHICULE MODELE / CATEGORIE / UNITE
INSERT INTO admin (nom, email, mot_de_passe, date_creation) VALUES
('Rakoto', 'rakoto@taxibrousse.mg', '123456', NOW()),
('Rasoa', 'rasoa@taxibrousse.mg', '123456', NOW());

INSERT INTO vehicule_modele (marque, modele, consommation_l_100km) VALUES
('Mercedes', 'Sprinter 15 places', 12.5),
('Mercedes', 'Sprinter 18 places', 13.8);

INSERT INTO categorie (code, nom, ordre, active) VALUES
('STD', 'Standard', 1, TRUE),
('PREM', 'Premium', 2, TRUE);

INSERT INTO unite (nom, code) VALUES
('Kilogramme', 'kg'),
('Litre', 'l'),
('Place', 'pl'),
('Pourcent','%');

-- VEHICULES & HISTORIQUE CONSOMMATION
INSERT INTO vehicule (immatriculation, consommation_l_100km, id_vehicule_modele) VALUES
('1234TAA22', NULL, 1),
('2345TAB4', 13.5, 1),
('3456TAC422', NULL, 2),
('4567TAD4', NULL, 2),
('5678TAE22', NULL, 2);

INSERT INTO historique_consommation (date_conso, consommation_l_100km, id_vehicule) VALUES
(CURRENT_DATE - 5, 13.5, 2);

INSERT INTO vehicule_statut (libelle) VALUES
('disponible'),
('en_maintenance'),
('en_panne');

-- CARACTERISTIQUES / CARACTERISTIQUE_CATEGORIE
INSERT INTO caracteristique (libelle, id_unite) VALUES
('nb_places', (SELECT id_unite FROM unite WHERE code = 'pl')),
('poids_bagage_max', (SELECT id_unite FROM unite WHERE code = 'kg'));

-- Nombre de places par catégorie
INSERT INTO caracteristique_categorie (valeur, id_categorie, id_caracteristique)
VALUES
('10', (SELECT id_categorie FROM categorie WHERE code = 'STD'), (SELECT id_caracteristique FROM caracteristique WHERE libelle='nb_places')),
('8', (SELECT id_categorie FROM categorie WHERE code = 'PREM'), (SELECT id_caracteristique FROM caracteristique WHERE libelle='nb_places'));

-- VILLES / GARES / TRAJETS / CHAUFFEURS
INSERT INTO ville (libelle) VALUES
('Antananarivo'),('Toamasina'),('Fianarantsoa'),('Mahajanga'),('Toliara');

INSERT INTO gare (nom, adresse, active, id_ville) VALUES
('Gare Cotisse', 'Anosizato', TRUE, 1),
('Gare Kofmad', 'Tanambao', TRUE, 2),
('Gare Fianarantsoa', 'Andranofasika', TRUE, 3),
('Gare Mahajanga', 'Tsaramandroso', TRUE, 4),
('Gare Toliara', 'Sanfil', TRUE, 5);

INSERT INTO trajet (distance_km, duree_estimee_minutes, id_gare_depart, id_gare_arrivee, active) VALUES
(350, 480, 1, 2, TRUE),
(410, 540, 1, 3, TRUE),
(560, 720, 1, 4, TRUE),
(930, 1080, 1, 5, TRUE),
(350, 480, 2, 1, TRUE);

INSERT INTO chauffeur (nom, prenom, telephone) VALUES
('Rakoto', 'Jean', '0341122334'),
('Rabe', 'Luc', '0322233445'),
('Randria', 'Paul', '0333344556'),
('Rasoa', 'Clara', '0344455667'),
('Razafy', 'Hery', '0385566778');

-- CLIENT / COMMANDE / PAIEMENT / REGLE
INSERT INTO client (nom, prenom, telephone, email) VALUES
('Rabe', 'Michel', '0349988776', NULL),
('Rasoanaivo', 'Marie', '0328877665', 'marie@gmail.com'),
('Randriamanana', 'Paul', '0337766554', NULL),
('Rakotomanga', 'Lina', '0346655443', 'lina@gmail.com'),
('Razafy', 'Hery', '0385544332', NULL);

INSERT INTO methode_paiement (libelle) VALUES
('Especes'),('MVola'),('Orange Money'),('Airtel Money');

INSERT INTO paiement_statut (libelle) VALUES
('partiel'),('complet');

INSERT INTO regle_gestion (libelle, valeur, id_unite) VALUES
('bagage_normal_personne', '3', (SELECT id_unite FROM unite WHERE code='kg')),
('pourcentage_reservation', '50', (SELECT id_unite FROM unite WHERE code='%'));

-- VOYAGE STATUT / BILLET STATUT
INSERT INTO voyage_statut (libelle) VALUES
('planifie'),('en_cours'),('termine'),('annule');

INSERT INTO billet_statut (libelle) VALUES
('reserve'),('paye'),('disponible');

-- VOYAGES
INSERT INTO voyage (date_depart, id_chauffeur, id_vehicule, id_trajet, id_voyage_statut) VALUES
(NOW() + INTERVAL '1 day', 1, 4, 1, 1),
(NOW() + INTERVAL '2 days', 2, 5, 2, 1),
(NOW() + INTERVAL '3 days', 3, 6, 3, 1),
(NOW() + INTERVAL '4 days', 4, 7, 4, 1),
(NOW() + INTERVAL '5 days', 5, 8, 5, 1);

-- TARIFS (STD=80000, PREM=145000)
INSERT INTO tarif (date_tarif, tarif, tarif_surplus_bagage, id_categorie, id_trajet) VALUES
(CURRENT_DATE, 80000, 2000, (SELECT id_categorie FROM categorie WHERE code='STD'), 1),
(CURRENT_DATE, 145000, 2500, (SELECT id_categorie FROM categorie WHERE code='PREM'), 1);

-- =========================================
-- FONCTIONS & TRIGGERS
-- =========================================

-- 1️⃣ Génération des places
DROP FUNCTION IF EXISTS fn_generer_places_vehicule(INT) CASCADE;
CREATE OR REPLACE FUNCTION fn_generer_places_vehicule(p_id_vehicule INT)
RETURNS VOID
LANGUAGE plpgsql
AS $$
DECLARE
    rec RECORD;
    v_numero INT := 1;
BEGIN
    DELETE FROM place WHERE id_vehicule = p_id_vehicule;

    FOR rec IN
        SELECT c.id_categorie, cc.valeur::INT AS nb_places
        FROM caracteristique_categorie cc
        JOIN caracteristique car ON car.id_caracteristique = cc.id_caracteristique
        JOIN categorie c ON c.id_categorie = cc.id_categorie
        WHERE car.libelle = 'nb_places'
        ORDER BY c.ordre
    LOOP
        FOR i IN 1..rec.nb_places LOOP
            INSERT INTO place (numero, id_vehicule, id_categorie)
            VALUES (v_numero, p_id_vehicule, rec.id_categorie);
            v_numero := v_numero + 1;
        END LOOP;
    END LOOP;
END;
$$;

-- Trigger après insert vehicule
DROP TRIGGER IF EXISTS tgr_vehicule_after_insert_places ON vehicule;
CREATE OR REPLACE FUNCTION trg_vehicule_after_insert_places()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    PERFORM fn_generer_places_vehicule(NEW.id_vehicule);
    RETURN NEW;
END;
$$;

CREATE TRIGGER tgr_vehicule_after_insert_places
AFTER INSERT ON vehicule
FOR EACH ROW
EXECUTE FUNCTION trg_vehicule_after_insert_places();

-- 2️⃣ Génération des billets
DROP FUNCTION IF EXISTS fn_generer_billets_voyage(INT) CASCADE;
CREATE OR REPLACE FUNCTION fn_generer_billets_voyage(p_id_voyage INT)
RETURNS VOID
LANGUAGE plpgsql
AS $$
DECLARE
    v_id_vehicule INT;
    v_id_trajet INT;
BEGIN
    SELECT id_vehicule, id_trajet INTO v_id_vehicule, v_id_trajet
    FROM voyage WHERE id_voyage = p_id_voyage;

    DELETE FROM billet WHERE id_voyage = p_id_voyage;

    INSERT INTO billet (code_billet, montant_total, statut, id_voyage, id_place)
    SELECT
        'V' || p_id_voyage || '-PL' || p.numero || '-' || substr(md5(random()::text),1,6),
        CASE WHEN c.code='STD' THEN 80000 ELSE 145000 END,
        'disponible',
        p_id_voyage,
        p.id_place
    FROM place p
    JOIN categorie c ON c.id_categorie = p.id_categorie
    WHERE p.id_vehicule = v_id_vehicule
    ORDER BY p.numero;
END;
$$;

-- Trigger après insert voyage
DROP TRIGGER IF EXISTS tgr_voyage_after_insert_billets ON voyage;
CREATE OR REPLACE FUNCTION trg_voyage_after_insert_billets()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    PERFORM fn_generer_billets_voyage(NEW.id_voyage);
    RETURN NEW;
END;
$$;

CREATE TRIGGER tgr_voyage_after_insert_billets
AFTER INSERT ON voyage
FOR EACH ROW
EXECUTE FUNCTION trg_voyage_after_insert_billets();
