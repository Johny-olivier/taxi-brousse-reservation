-- Actualisation des places des véhicules
SELECT fn_generer_places_vehicule(id_vehicule)
FROM vehicule;

-- Actualisation des billets des voyages
SELECT fn_generer_billets_voyage(id_voyage)
FROM voyage;
