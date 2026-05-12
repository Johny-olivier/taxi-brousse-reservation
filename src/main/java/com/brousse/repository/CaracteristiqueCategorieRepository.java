package com.brousse.repository;

import com.brousse.model.CaracteristiqueCategorie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CaracteristiqueCategorieRepository extends JpaRepository<CaracteristiqueCategorie, Integer> {
    List<CaracteristiqueCategorie> findByCategorie_Id(Integer idCategorie);

    Optional<CaracteristiqueCategorie> findByCategorie_CodeAndCaracteristique_Libelle(String codeCategorie, String libelleCaracteristique);

    @Query("""
        select cc.valeur
        from CaracteristiqueCategorie cc
        join cc.caracteristique c
        where cc.categorie.id = :idCategorie
          and lower(c.libelle) = 'nb_places'
    """)
    Optional<String> findValeurNbPlaces(@Param("idCategorie") Integer idCategorie);
}