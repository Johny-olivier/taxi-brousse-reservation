package com.brousse.repository;

import com.brousse.model.Tarif;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TarifRepository extends JpaRepository<Tarif, Integer> {

    List<Tarif> findByTrajet_IdAndCategorie_IdOrderByDateTarifDesc(Integer idTrajet, Integer idCategorie);

    Optional<Tarif> findFirstByTrajet_IdAndCategorie_IdOrderByDateTarifDesc(Integer idTrajet, Integer idCategorie);

    List<Tarif> findByDateTarifBetweenOrderByDateTarifDesc(LocalDate debut, LocalDate fin);

    Optional<Tarif> findTopByTrajet_IdAndCategorie_IdAndDateTarifLessThanEqualOrderByDateTarifDesc(
            Integer idTrajet,
            Integer idCategorie,
            LocalDate dateTarif
    );

    @Query("""
        SELECT t
        FROM Tarif t
        WHERE t.trajet.id = :trajetId
        AND t.categorie.id = :categorieId
        ORDER BY t.dateTarif DESC
        LIMIT 1
    """)
    Optional<Tarif> findTarifActuelByTrajetAndCategorie(
        @Param("trajetId") Integer trajetId, 
        @Param("categorieId") Integer categorieId
    );
}