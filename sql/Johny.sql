    CREATE OR REPLACE FUNCTION fn_generer_places_vehicule(
        p_id_vehicule INT
    )
    RETURNS VOID
    LANGUAGE plpgsql
    AS $$
    DECLARE
        v_id_cat_std INT;
        v_id_cat_prem INT;
    BEGIN
        SELECT id_categorie INTO v_id_cat_std FROM categorie WHERE code = 'STD';
        SELECT id_categorie INTO v_id_cat_prem FROM categorie WHERE code = 'PREM';

        IF v_id_cat_std IS NULL OR v_id_cat_prem IS NULL THEN
            RAISE EXCEPTION 'Catégories STD ou PREM manquantes';
        END IF;

        DELETE FROM place WHERE id_vehicule = p_id_vehicule;

        INSERT INTO place (numero, id_vehicule, id_categorie)
        SELECT
            gs,
            p_id_vehicule,
            CASE
                -- Premium (ex: premières rangées / fenêtres)
                WHEN gs IN (1,2,3,4,5,6,7,8)
                    THEN v_id_cat_prem
                ELSE
                    v_id_cat_std
            END
        FROM generate_series(1,32) gs;
    END;
    $$;

    -- Trigger véhicule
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


    CREATE OR REPLACE FUNCTION fn_generer_billets_voyage(p_id_voyage INT)
    RETURNS VOID
    LANGUAGE plpgsql
    AS $$
    DECLARE
        v_id_vehicule INT;
        v_id_trajet INT;
    BEGIN
        -- Récupérer véhicule + trajet
        SELECT id_vehicule, id_trajet
        INTO v_id_vehicule, v_id_trajet
        FROM voyage
        WHERE id_voyage = p_id_voyage;

        IF v_id_vehicule IS NULL OR v_id_trajet IS NULL THEN
            RAISE EXCEPTION 'Voyage % introuvable (vehicule ou trajet manquant)', p_id_voyage;
        END IF;

        -- Supprimer les billets existants pour éviter doublons
        DELETE FROM billet WHERE id_voyage = p_id_voyage;

        -- Générer un billet par place du véhicule
        INSERT INTO billet (code_billet, montant_total, statut, id_voyage, id_place)
        SELECT
            'V' || p_id_voyage || '-PL' || p.numero || '-' || substr(md5(random()::text),1,6) AS code_billet,
            COALESCE(
                (SELECT t.tarif
                FROM tarif t
                WHERE t.id_trajet = v_id_trajet
                AND t.id_categorie = p.id_categorie
                ORDER BY t.date_tarif DESC
                LIMIT 1),
                0
            ) AS montant_total,
            'disponible' AS statut,
            p_id_voyage,
            p.id_place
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


    CREATE OR REPLACE FUNCTION fn_generer_places_vehicule_quota(
        p_id_vehicule INT,
        p_nb_premium INT,
        p_nb_vip INT,
        p_nb_standard INT
    )
    RETURNS VOID
    LANGUAGE plpgsql
    AS $$
    DECLARE
        v_id_cat_premium INT;
        v_id_cat_vip INT;
        v_id_cat_standard INT;
        v_numero INT := 1;
    BEGIN
        -- Récupération des catégories
        SELECT id_categorie INTO v_id_cat_premium FROM categorie WHERE code = 'PREM';
        SELECT id_categorie INTO v_id_cat_vip FROM categorie WHERE code = 'VIP';
        SELECT id_categorie INTO v_id_cat_standard FROM categorie WHERE code = 'STD';

        IF v_id_cat_premium IS NULL OR v_id_cat_standard IS NULL THEN
            RAISE EXCEPTION 'Catégories manquantes (PREM / STD)';
        END IF;

        -- Nettoyage des anciennes places
        DELETE FROM place WHERE id_vehicule = p_id_vehicule;

        ----------------------------------------------------------------
        -- PREMIUM
        ----------------------------------------------------------------
        FOR i IN 1..p_nb_premium LOOP
            INSERT INTO place (numero, id_vehicule, id_categorie)
            VALUES (v_numero, p_id_vehicule, v_id_cat_premium);
            v_numero := v_numero + 1;
        END LOOP;

        ----------------------------------------------------------------
        -- VIP
        ----------------------------------------------------------------
        FOR i IN 1..p_nb_vip LOOP
            INSERT INTO place (numero, id_vehicule, id_categorie)
            VALUES (v_numero, p_id_vehicule, v_id_cat_vip);
            v_numero := v_numero + 1;
        END LOOP;

        ----------------------------------------------------------------
        -- STANDARD
        ----------------------------------------------------------------
        FOR i IN 1..p_nb_standard LOOP
            INSERT INTO place (numero, id_vehicule, id_categorie)
            VALUES (v_numero, p_id_vehicule, v_id_cat_standard);
            v_numero := v_numero + 1;
        END LOOP;

    END;
    $$;



    CREATE OR REPLACE FUNCTION trg_vehicule_after_insert_places()
    RETURNS TRIGGER
    LANGUAGE plpgsql
    AS $$
    BEGIN
        -- valeurs par défaut (modifiable)
        PERFORM fn_generer_places_vehicule_quota(
            NEW.id_vehicule,
            10,  -- premium
            4,   -- vip
            18   -- standard
        );
        RETURN NEW;
    END;
    $$;

    DROP TRIGGER IF EXISTS tgr_vehicule_after_insert_places ON vehicule;

    CREATE TRIGGER tgr_vehicule_after_insert_places
    AFTER INSERT ON vehicule
    FOR EACH ROW
    EXECUTE FUNCTION trg_vehicule_after_insert_places();
