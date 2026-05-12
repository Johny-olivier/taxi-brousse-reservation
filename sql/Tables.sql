-- Nettoyage si tu veux rejouer le script
DROP TABLE IF EXISTS tarif, details_commande, bagage, statut_billet, billet, statut_voyage, voyage,
    trajet, statut_paiement, paiement, gare, caracteristique_categorie, caracteristique, ville,
    chauffeur, regle_gestion, paiement_statut, commande, methode_paiement, client, billet_statut,
    voyage_statut, vehicule_maintenance, place, statut_vehicule, vehicule_statut, historique_consommation,
    vehicule, unite, categorie, vehicule_modele, admin CASCADE;

-- =========================================================
-- ADMIN
-- =========================================================
CREATE TABLE admin (
    id_admin SERIAL PRIMARY KEY,
    nom VARCHAR(50) NOT NULL,
    email VARCHAR(50) NOT NULL,
    mot_de_passe VARCHAR(50) NOT NULL,
    date_creation TIMESTAMP NOT NULL
);

-- =========================================================
-- REFERENTIEL VEHICULE
-- =========================================================
CREATE TABLE vehicule_modele (
    id_vehicule_modele SERIAL PRIMARY KEY,
    marque VARCHAR(50) NOT NULL,
    modele VARCHAR(50) NOT NULL,
    consommation_l_100km DECIMAL(15,2)
);

CREATE TABLE categorie (
    id_categorie SERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    nom VARCHAR(50) NOT NULL,
    ordre INT NOT NULL,
    active BOOLEAN NOT NULL
);

CREATE TABLE unite (
    id_unite SERIAL PRIMARY KEY,
    nom VARCHAR(50) NOT NULL,
    code VARCHAR(50) NOT NULL
);

CREATE TABLE vehicule (
    id_vehicule SERIAL PRIMARY KEY,
    immatriculation VARCHAR(50) NOT NULL UNIQUE,
    consommation_l_100km DECIMAL(15,2),
    id_categorie INT NOT NULL,
    id_vehicule_modele INT NOT NULL,
    CONSTRAINT fk_vehicule_categorie
        FOREIGN KEY (id_categorie) REFERENCES categorie(id_categorie),
    CONSTRAINT fk_vehicule_modele
        FOREIGN KEY (id_vehicule_modele) REFERENCES vehicule_modele(id_vehicule_modele)
);

CREATE TABLE historique_consommation (
    id_historique_consommation SERIAL PRIMARY KEY,
    date_conso DATE NOT NULL,
    consommation_l_100km DECIMAL(15,2) NOT NULL,
    id_vehicule INT NOT NULL,
    CONSTRAINT fk_hist_conso_vehicule
        FOREIGN KEY (id_vehicule) REFERENCES vehicule(id_vehicule)
);

CREATE TABLE vehicule_statut (
    id_vehicule_statut SERIAL PRIMARY KEY,
    libelle VARCHAR(50) NOT NULL
);

CREATE TABLE statut_vehicule (
    id_statut_vehicule SERIAL PRIMARY KEY,
    date_statut DATE NOT NULL,
    id_vehicule_statut INT NOT NULL,
    id_vehicule INT NOT NULL,
    CONSTRAINT fk_statut_vehicule_ref
        FOREIGN KEY (id_vehicule_statut) REFERENCES vehicule_statut(id_vehicule_statut),
    CONSTRAINT fk_statut_vehicule_vehicule
        FOREIGN KEY (id_vehicule) REFERENCES vehicule(id_vehicule)
);

CREATE TABLE place (
    id_place SERIAL PRIMARY KEY,
    numero INT NOT NULL,
    id_vehicule INT NOT NULL,
    CONSTRAINT fk_place_vehicule
        FOREIGN KEY (id_vehicule) REFERENCES vehicule(id_vehicule)
);

CREATE TABLE vehicule_maintenance (
    id_vehicule_maintenance SERIAL PRIMARY KEY,
    date_maintenance TIMESTAMP NOT NULL,
    date_fin TIMESTAMP,
    description VARCHAR(100) NOT NULL,
    cout DECIMAL(15,2),
    id_vehicule INT NOT NULL,
    CONSTRAINT fk_maintenance_vehicule
        FOREIGN KEY (id_vehicule) REFERENCES vehicule(id_vehicule)
);

-- =========================================================
-- STATUTS VOYAGE / BILLET
-- =========================================================
CREATE TABLE voyage_statut (
    id_voyage_statut SERIAL PRIMARY KEY,
    libelle VARCHAR(50) NOT NULL
);

CREATE TABLE billet_statut (
    id_billet_statut SERIAL PRIMARY KEY,
    libelle VARCHAR(50) NOT NULL
);

-- =========================================================
-- CLIENT / COMMANDE / PAIEMENT
-- =========================================================
CREATE TABLE client (
    id_client SERIAL PRIMARY KEY,
    nom VARCHAR(50) NOT NULL,
    prenom VARCHAR(50) NOT NULL,
    telephone VARCHAR(50) NOT NULL,
    email VARCHAR(50)
);

CREATE TABLE methode_paiement (
    id_methode_paiement SERIAL PRIMARY KEY,
    libelle VARCHAR(50) NOT NULL
);

CREATE TABLE commande (
    id_commande SERIAL PRIMARY KEY,
    montant_total DECIMAL(15,2) NOT NULL,
    date_ TIMESTAMP NOT NULL,
    id_client INT NOT NULL,
    CONSTRAINT fk_commande_client
        FOREIGN KEY (id_client) REFERENCES client(id_client)
);

CREATE TABLE paiement_statut (
    id_paiement_statut SERIAL PRIMARY KEY,
    libelle VARCHAR(50) NOT NULL
);

CREATE TABLE regle_gestion (
    id_regle_gestion SERIAL PRIMARY KEY,
    libelle VARCHAR(50) NOT NULL,
    valeur VARCHAR(50) NOT NULL,
    id_unite INT NOT NULL,
    CONSTRAINT fk_regle_unite
        FOREIGN KEY (id_unite) REFERENCES unite(id_unite)
);

CREATE TABLE paiement (
    id_paiement SERIAL PRIMARY KEY,
    montant DECIMAL(15,2) NOT NULL,
    date_paiement TIMESTAMP NOT NULL,
    id_commande INT NOT NULL,
    id_methode_paiement INT NOT NULL,
    CONSTRAINT fk_paiement_commande
        FOREIGN KEY (id_commande) REFERENCES commande(id_commande),
    CONSTRAINT fk_paiement_methode
        FOREIGN KEY (id_methode_paiement) REFERENCES methode_paiement(id_methode_paiement)
);

CREATE TABLE statut_paiement (
    id_statut_paiement SERIAL PRIMARY KEY,
    date_statut TIMESTAMP NOT NULL,
    id_paiement_statut INT NOT NULL,
    id_paiement INT NOT NULL,
    CONSTRAINT fk_statut_paiement_ref
        FOREIGN KEY (id_paiement_statut) REFERENCES paiement_statut(id_paiement_statut),
    CONSTRAINT fk_statut_paiement_paiement
        FOREIGN KEY (id_paiement) REFERENCES paiement(id_paiement)
);

-- =========================================================
-- CHAUFFEUR / VILLE / GARE / TRAJET / VOYAGE
-- =========================================================
CREATE TABLE chauffeur (
    id_chauffeur SERIAL PRIMARY KEY,
    nom VARCHAR(50) NOT NULL,
    prenom VARCHAR(50) NOT NULL,
    telephone VARCHAR(50) NOT NULL
);

CREATE TABLE ville (
    id_ville SERIAL PRIMARY KEY,
    libelle VARCHAR(50) NOT NULL
);

CREATE TABLE caracteristique (
    id_caracteristique SERIAL PRIMARY KEY,
    libelle VARCHAR(50) NOT NULL,
    id_unite INT NOT NULL,
    CONSTRAINT fk_caracteristique_unite
        FOREIGN KEY (id_unite) REFERENCES unite(id_unite)
);

CREATE TABLE caracteristique_categorie (
    id_caracteristique_categorie SERIAL PRIMARY KEY,
    valeur VARCHAR(50) NOT NULL,
    id_categorie INT NOT NULL,
    id_caracteristique INT NOT NULL,
    CONSTRAINT fk_car_cat_categorie
        FOREIGN KEY (id_categorie) REFERENCES categorie(id_categorie),
    CONSTRAINT fk_car_cat_caracteristique
        FOREIGN KEY (id_caracteristique) REFERENCES caracteristique(id_caracteristique)
);

CREATE TABLE gare (
    id_gare SERIAL PRIMARY KEY,
    nom VARCHAR(50) NOT NULL,
    adresse VARCHAR(50),
    active BOOLEAN NOT NULL,
    id_ville INT NOT NULL,
    CONSTRAINT fk_gare_ville
        FOREIGN KEY (id_ville) REFERENCES ville(id_ville)
);

CREATE TABLE trajet (
    id_trajet SERIAL PRIMARY KEY,
    distance_km DECIMAL(15,2) NOT NULL,
    duree_estimee_minutes DECIMAL(15,2),
    id_gare_arrivee INT NOT NULL,
    id_gare_depart INT NOT NULL,
    CONSTRAINT fk_trajet_gare_arrivee
        FOREIGN KEY (id_gare_arrivee) REFERENCES gare(id_gare),
    CONSTRAINT fk_trajet_gare_depart
        FOREIGN KEY (id_gare_depart) REFERENCES gare(id_gare)
);

CREATE TABLE voyage (
    id_voyage SERIAL PRIMARY KEY,
    date_depart TIMESTAMP NOT NULL,
    id_chauffeur INT NOT NULL,
    id_vehicule INT NOT NULL,
    id_trajet INT NOT NULL,
    CONSTRAINT fk_voyage_chauffeur
        FOREIGN KEY (id_chauffeur) REFERENCES chauffeur(id_chauffeur),
    CONSTRAINT fk_voyage_vehicule
        FOREIGN KEY (id_vehicule) REFERENCES vehicule(id_vehicule),
    CONSTRAINT fk_voyage_trajet
        FOREIGN KEY (id_trajet) REFERENCES trajet(id_trajet)
);

CREATE TABLE statut_voyage (
    id_statut_voyage SERIAL PRIMARY KEY,
    date_statut TIMESTAMP NOT NULL,
    id_voyage_statut INT NOT NULL,
    id_voyage INT NOT NULL,
    CONSTRAINT fk_statut_voyage_ref
        FOREIGN KEY (id_voyage_statut) REFERENCES voyage_statut(id_voyage_statut),
    CONSTRAINT fk_statut_voyage_voyage
        FOREIGN KEY (id_voyage) REFERENCES voyage(id_voyage)
);

-- =========================================================
-- BILLET / STATUT BILLET / BAGAGE / DETAILS COMMANDE
-- =========================================================
CREATE TABLE billet (
    id_billet SERIAL PRIMARY KEY,
    code_billet VARCHAR(50) NOT NULL,
    montant_total DECIMAL(15,2) NOT NULL,
    statut VARCHAR(50),
    id_voyage INT NOT NULL,
    id_place INT NOT NULL,
    CONSTRAINT fk_billet_voyage
        FOREIGN KEY (id_voyage) REFERENCES voyage(id_voyage),
    CONSTRAINT fk_billet_place
        FOREIGN KEY (id_place) REFERENCES place(id_place)
);

CREATE TABLE statut_billet (
    id_statut_billet SERIAL PRIMARY KEY,
    date_statut TIMESTAMP NOT NULL,
    id_billet_statut INT NOT NULL,
    id_billet INT NOT NULL,
    CONSTRAINT fk_statut_billet_ref
        FOREIGN KEY (id_billet_statut) REFERENCES billet_statut(id_billet_statut),
    CONSTRAINT fk_statut_billet_billet
        FOREIGN KEY (id_billet) REFERENCES billet(id_billet)
);

CREATE TABLE bagage (
    id_bagage SERIAL PRIMARY KEY,
    nombre_sacs INT,
    poids_total DECIMAL(15,2) NOT NULL,
    id_billet INT NOT NULL,
    CONSTRAINT fk_bagage_billet
        FOREIGN KEY (id_billet) REFERENCES billet(id_billet)
);

CREATE TABLE details_commande (
    id_detail_commande SERIAL PRIMARY KEY,
    id_billet INT NOT NULL,
    id_commande INT NOT NULL,
    CONSTRAINT fk_details_commande_billet
        FOREIGN KEY (id_billet) REFERENCES billet(id_billet),
    CONSTRAINT fk_details_commande_commande
        FOREIGN KEY (id_commande) REFERENCES commande(id_commande)
);

-- =========================================================
-- TARIF
-- =========================================================
CREATE TABLE tarif (
    id_tarif SERIAL PRIMARY KEY,
    date_tarif DATE NOT NULL,
    tarif DECIMAL(15,2) NOT NULL,
    tarif_surplus_bagage DECIMAL(15,2),
    id_categorie INT NOT NULL,
    id_trajet INT NOT NULL,
    CONSTRAINT fk_tarif_categorie
        FOREIGN KEY (id_categorie) REFERENCES categorie(id_categorie),
    CONSTRAINT fk_tarif_trajet
        FOREIGN KEY (id_trajet) REFERENCES trajet(id_trajet)
);

ALTER TABLE place
ADD CONSTRAINT uq_place_vehicule_numero UNIQUE (id_vehicule, numero);

ALTER TABLE billet
ADD CONSTRAINT uq_billet_code UNIQUE (code_billet);

