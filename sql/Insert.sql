-- ADMIN / VEHICULE MODELE / CATEGORIE / UNITE

INSERT INTO admin (nom, email, mot_de_passe, date_creation) VALUES
('Rakoto', 'rakoto@taxibrousse.mg', '123456', NOW()),
('Rasoa', 'rasoa@taxibrousse.mg', '123456', NOW());

INSERT INTO vehicule_modele (marque, modele, consommation_l_100km) VALUES
('Mercedes', 'Sprinter 15 places', 12.5),
('Mercedes', 'Sprinter 18 places', 13.8);

INSERT INTO categorie (code, nom, ordre, active) VALUES
('STD', 'Standard', 1, TRUE),
('PREM', 'Premium', 2, TRUE),
('VIP', 'VIP', 3, TRUE);

INSERT INTO unite (nom, code) VALUES
('Kilogramme', 'kg'),
('Litre', 'l'),
('Place', 'pl'),
('Pourcent','%');

-- VEHICULES & HISTORIQUE CONSOMMATION

INSERT INTO vehicule (immatriculation, consommation_l_100km, id_vehicule_modele) VALUES
('1234TAA', null, 1),
('2345TAB', 13.5, 1),
('3456TAC', null, 2),
('4567TAD', null, 2),
('5678TAE', null, 2);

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
('6', (SELECT id_categorie FROM categorie WHERE code = 'PREM'), (SELECT id_caracteristique FROM caracteristique WHERE libelle='nb_places')),
('2', (SELECT id_categorie FROM categorie WHERE code = 'VIP'), (SELECT id_caracteristique FROM caracteristique WHERE libelle='nb_places'));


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
(350, 480, 1, 2, true),
(410, 540, 1, 3, true),
(560, 720, 1, 4, true),
(930, 1080, 1, 5, true),
(350, 480, 2, 1, true);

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

-- VOYAGE STATUT / BILLET STATUT / VOYAGES / TARIFS
INSERT INTO voyage_statut (libelle) VALUES
('planifie'),('en_cours'),('termine'),('annule');

INSERT INTO billet_statut (libelle) VALUES
('reserve'),('paye'),('disponible');

-- Voyages
INSERT INTO voyage (date_depart, id_chauffeur, id_vehicule, id_trajet, id_voyage_statut) VALUES
(NOW() + INTERVAL '1 day', 1, 1, 1, 1),
(NOW() + INTERVAL '2 days', 2, 2, 2, 1),
(NOW() + INTERVAL '3 days', 3, 3, 3, 1),
(NOW() + INTERVAL '4 days', 4, 4, 4, 1),
(NOW() + INTERVAL '5 days', 5, 5, 5, 1);

-- Tarifs basés sur la catégorie de la place
INSERT INTO tarif (date_tarif, tarif, tarif_surplus_bagage, id_categorie, id_trajet) VALUES
(CURRENT_DATE, 80000, 2000, (SELECT id_categorie FROM categorie WHERE code='STD'), 1),
(CURRENT_DATE, 145000, 2000, (SELECT id_categorie FROM categorie WHERE code='PREM'), 1),
(CURRENT_DATE, 180000, 2000, (SELECT id_categorie FROM categorie WHERE code='VIP'), 1);


