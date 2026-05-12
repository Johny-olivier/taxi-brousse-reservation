package com.brousse.repository;

import com.brousse.model.Billet;
import com.brousse.model.StatutBillet;
import com.brousse.model.Voyage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BilletRepository extends JpaRepository<Billet, Integer> {
    List<Billet> findAllByVoyage(Voyage voyage);
    List<Billet> findByVoyage_IdOrderByIdAsc(Integer idVoyage);
    Optional<Billet> findByCodeBillet(String codeBillet);

    long countByVoyage_Id(Integer idVoyage);
    long countByVoyage_IdAndStatut(Integer idVoyage, String statut);

    boolean existsByPlace_IdAndVoyage_Id(Integer idPlace, Integer idVoyage);

    Optional<Billet> findFirstByVoyage_IdAndPlace_Id(Integer idVoyage, Integer idPlace);

     @Query("""
           select sb
           from StatutBillet sb
           where sb.billet.id = :idBillet
           order by sb.dateStatut desc
           """)
    Optional<StatutBillet> findDernierStatut(Integer idBillet);

    List<Billet> findByVoyage_Id(Integer voyageId);

    @Query("""
        select b
        from Billet b
        join fetch b.place p
        where b.voyage.id = :idVoyage
        order by p.numero asc
    """)
    List<Billet> findBilletsVoyageOrderByNumero(@Param("idVoyage") Integer idVoyage);

    @Query("""
        select count(b)
        from Billet b
        where b.voyage.id = :idVoyage
          and lower(coalesce(b.statut,'')) = lower(:statut)
    """)
    long countByVoyageAndStatut(@Param("idVoyage") Integer idVoyage, @Param("statut") String statut);

    @Query("""
        select coalesce(sum(b.montantTotal), 0)
        from Billet b
        join b.voyage v
        where v.trajet.id = :trajetId
        and lower(coalesce(b.statut,'')) = 'paye'
    """)
    BigDecimal sumCAByTrajet(@Param("trajetId") Integer trajetId);

    @Query("""
        select coalesce(sum(b.montantTotal), 0)
        from Billet b
        join b.voyage v
        where v.trajet.id = :trajetId
        and v.dateDepart between :debut and :fin
        and lower(coalesce(b.statut,'')) = 'paye'
    """)
    BigDecimal sumCAByTrajetAndPeriode(@Param("trajetId") Integer trajetId,
                                    @Param("debut") LocalDateTime debut,
                                    @Param("fin") LocalDateTime fin);

    @Query("""
        select coalesce(sum(b.montantTotal), 0)
        from Billet b
        join b.voyage v
        where lower(coalesce(b.statut,'')) = 'paye'
        and (:trajetId is null or v.trajet.id = :trajetId)
        and (:dateDebut is null or v.dateDepart >= :dateDebut)
        and (:dateFin is null or v.dateDepart <= :dateFin)
    """)
    BigDecimal sumCA(
            @Param("trajetId") Integer trajetId,
            @Param("dateDebut") LocalDateTime dateDebut,
            @Param("dateFin") LocalDateTime dateFin
    );

    @Query("""
    select coalesce(sum(b.montantTotal), 0)
    from Billet b
    where lower(coalesce(b.statut,'')) = 'paye'
""")
BigDecimal sumCA_All();

@Query("""
    select coalesce(sum(b.montantTotal), 0)
    from Billet b
    join b.voyage v
    where lower(coalesce(b.statut,'')) = 'paye'
      and v.trajet.id = :trajetId
""")
BigDecimal sumCA_ByTrajet(@Param("trajetId") Integer trajetId);

@Query("""
    select coalesce(sum(b.montantTotal), 0)
    from Billet b
    join b.voyage v
    where lower(coalesce(b.statut,'')) = 'paye'
      and v.dateDepart between :debut and :fin
""")
BigDecimal sumCA_ByDates(@Param("debut") LocalDateTime debut,
                         @Param("fin") LocalDateTime fin);

@Query("""
    select coalesce(sum(b.montantTotal), 0)
    from Billet b
    join b.voyage v
    where lower(coalesce(b.statut,'')) = 'paye'
      and v.trajet.id = :trajetId
      and v.dateDepart between :debut and :fin
""")
BigDecimal sumCA_ByTrajetAndDates(@Param("trajetId") Integer trajetId,
                                 @Param("debut") LocalDateTime debut,
                                 @Param("fin") LocalDateTime fin);


                                 @Query(value = """
    SELECT 
        b.id_billet,
        b.code_billet,
        t.tarif AS montant_total,
        b.statut,
        b.id_voyage,
        b.id_place
    FROM billet b
    JOIN place p ON p.id_place = b.id_place
    JOIN categorie c ON c.id_categorie = p.id_categorie
    JOIN voyage v ON v.id_voyage = b.id_voyage
    JOIN tarif t 
        ON t.id_categorie = c.id_categorie
        AND t.id_trajet = v.id_trajet
    WHERE b.id_voyage = :idVoyage
""", nativeQuery = true)

List<Billet> findBilletByVoyage(@Param("idVoyage") Integer idVoyage);



}

