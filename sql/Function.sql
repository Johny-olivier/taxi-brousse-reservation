-- Generation automatique des places selon la catégorie du véhicule
CREATE OR REPLACE FUNCTION fn_generer_places_vehicule(p_id_vehicule INT)
RETURNS VOID
LANGUAGE plpgsql
AS $$
DECLARE
    v_code_categorie TEXT;
BEGIN
    -- On récupère le code de catégorie du véhicule
    SELECT c.code
    INTO v_code_categorie
    FROM vehicule v
    JOIN categorie c ON c.id_categorie = v.id_categorie
    WHERE v.id_vehicule = p_id_vehicule;

    IF v_code_categorie IS NULL THEN
        RAISE EXCEPTION 'Véhicule % introuvable ou catégorie manquante', p_id_vehicule;
    END IF;

    -- Sécurité : si la fonction est relancée, on recrée proprement
    DELETE FROM place WHERE id_vehicule = p_id_vehicule;

    -- ===== STD =====
    IF v_code_categorie = 'STD' THEN
        INSERT INTO place(numero, id_vehicule)
        SELECT gs, p_id_vehicule
        FROM generate_series(1, 32) gs;

    -- ===== PREM =====
    ELSIF v_code_categorie = 'PREM' THEN
        INSERT INTO place(numero, id_vehicule)
        SELECT n, p_id_vehicule
        FROM unnest(ARRAY[
            1,
            3,5,7,
            8,10,12,
            13,15,17,
            18,20,22,
            23,25,27,
            28,30,32
        ]) AS n;

    -- ===== VIP ===== (13 places selon ta liste)
    ELSIF v_code_categorie = 'VIP' THEN
        INSERT INTO place(numero, id_vehicule)
        SELECT n, p_id_vehicule
        FROM unnest(ARRAY[
            1,
            3,7,
            8,12,
            13,17,
            18,22,
            23,27,
            28,32
        ]) AS n;

    -- Catégorie inconnue => rien (ou tu peux lever une erreur)
    ELSE
        RAISE NOTICE 'Aucune règle de places pour la catégorie % (vehicule=%)', v_code_categorie, p_id_vehicule;
    END IF;
END;
$$;

CREATE OR REPLACE FUNCTION trg_vehicule_after_insert_places()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    PERFORM fn_generer_places_vehicule(NEW.id_vehicule);
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS tgr_vehicule_after_insert_places ON vehicule;

CREATE TRIGGER tgr_vehicule_after_insert_places
AFTER INSERT ON vehicule
FOR EACH ROW
EXECUTE FUNCTION trg_vehicule_after_insert_places();

-- Generation automatique des billets
CREATE OR REPLACE FUNCTION fn_generer_billets_voyage(p_id_voyage INT)
RETURNS VOID
LANGUAGE plpgsql
AS $$
DECLARE
    v_id_vehicule INT;
    v_id_trajet INT;
    v_id_categorie INT;
    v_tarif NUMERIC(15,2);
BEGIN
    -- Récupérer vehicule + trajet
    SELECT id_vehicule, id_trajet
    INTO v_id_vehicule, v_id_trajet
    FROM voyage
    WHERE id_voyage = p_id_voyage;

    IF v_id_vehicule IS NULL OR v_id_trajet IS NULL THEN
        RAISE EXCEPTION 'Voyage % introuvable (vehicule ou trajet manquant)', p_id_voyage;
    END IF;

    -- Catégorie du véhicule
    SELECT id_categorie
    INTO v_id_categorie
    FROM vehicule
    WHERE id_vehicule = v_id_vehicule;

    IF v_id_categorie IS NULL THEN
        RAISE EXCEPTION 'Catégorie manquante pour vehicule % (voyage %)', v_id_vehicule, p_id_voyage;
    END IF;

    -- Tarif le plus récent pour (trajet, categorie)
    SELECT t.tarif
    INTO v_tarif
    FROM tarif t
    WHERE t.id_trajet = v_id_trajet
      AND t.id_categorie = v_id_categorie
    ORDER BY t.date_tarif DESC
    LIMIT 1;

    IF v_tarif IS NULL THEN
        v_tarif := 0;
    END IF;

    -- Sécurité: supprimer billets existants pour ce voyage (si tu veux éviter doublons)
    -- Si tu préfères ne jamais supprimer, commente ce DELETE et garde ON CONFLICT DO NOTHING plus bas.
    DELETE FROM billet WHERE id_voyage = p_id_voyage;

    -- Générer 1 billet par place du véhicule
    INSERT INTO billet (code_billet, montant_total, statut, id_voyage, id_place)
    SELECT
        ('V' || p_id_voyage || '-PL' || p.numero || '-' || substr(md5(random()::text), 1, 6)) AS code_billet,
        v_tarif AS montant_total,
        'disponible' AS statut,
        p_id_voyage AS id_voyage,
        p.id_place AS id_place
    FROM place p
    WHERE p.id_vehicule = v_id_vehicule
    ORDER BY p.numero;

END;
$$;

CREATE OR REPLACE FUNCTION trg_voyage_after_insert_billets()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    PERFORM fn_generer_billets_voyage(NEW.id_voyage);
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS tgr_voyage_after_insert_billets ON voyage;

CREATE TRIGGER tgr_voyage_after_insert_billets
AFTER INSERT ON voyage
FOR EACH ROW
EXECUTE FUNCTION trg_voyage_after_insert_billets();