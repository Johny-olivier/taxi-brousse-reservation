package com.brousse.repository;

import com.brousse.model.Paiement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.query.Param;

public interface PaiementRepository extends JpaRepository<Paiement, Integer> {
    List<Paiement> findByCommande_IdOrderByDatePaiementDesc(Integer idCommande);

    List<Paiement> findByDatePaiementBetweenOrderByDatePaiementDesc(LocalDateTime debut, LocalDateTime fin);

    @Query("select coalesce(sum(p.montant), 0) from Paiement p where p.commande.id = :idCommande")
    Optional<BigDecimal> sumMontantByCommande(Integer idCommande);

    @Query("""
        select coalesce(sum(p.montant), 0)
        from Paiement p
        where exists (
            select 1
            from DetailsCommande dc
            join dc.billet b
            join b.voyage v
            where dc.commande = p.commande
            and (:trajetId is null or v.trajet.id = :trajetId)
            and (:dateDebut is null or v.dateDepart >= :dateDebut)
            and (:dateFin is null or v.dateDepart <= :dateFin)
        )
    """)
    BigDecimal sumCAByFiltres(@Param("trajetId") Integer trajetId,
                            @Param("dateDebut") LocalDateTime dateDebut,
                            @Param("dateFin") LocalDateTime dateFin);

    @Query("""
        select coalesce(sum(p.montant), 0)
        from Paiement p
        where exists (
            select 1
            from DetailsCommande dc
            join dc.billet b
            join b.voyage v
            where dc.commande = p.commande
        )
    """)
    BigDecimal sumCA_All();

    @Query("""
        select coalesce(sum(p.montant), 0)
        from Paiement p
        where exists (
            select 1
            from DetailsCommande dc
            join dc.billet b
            join b.voyage v
            where dc.commande = p.commande
              and v.trajet.id = :trajetId
        )
    """)
    BigDecimal sumCA_ByTrajet(@Param("trajetId") Integer trajetId);

    @Query("""
        select coalesce(sum(p.montant), 0)
        from Paiement p
        where exists (
            select 1
            from DetailsCommande dc
            join dc.billet b
            join b.voyage v
            where dc.commande = p.commande
              and v.dateDepart >= :dateDebut
              and v.dateDepart <= :dateFin
        )
    """)
    BigDecimal sumCA_ByDates(@Param("dateDebut") LocalDateTime dateDebut,
                            @Param("dateFin") LocalDateTime dateFin);

    @Query("""
        select coalesce(sum(p.montant), 0)
        from Paiement p
        where exists (
            select 1
            from DetailsCommande dc
            join dc.billet b
            join b.voyage v
            where dc.commande = p.commande
              and v.trajet.id = :trajetId
              and v.dateDepart >= :dateDebut
              and v.dateDepart <= :dateFin
        )
    """)
    BigDecimal sumCA_ByTrajetAndDates(@Param("trajetId") Integer trajetId,
                                     @Param("dateDebut") LocalDateTime dateDebut,
                                     @Param("dateFin") LocalDateTime dateFin);
}
