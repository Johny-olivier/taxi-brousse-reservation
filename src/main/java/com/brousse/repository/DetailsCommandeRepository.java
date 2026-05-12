package com.brousse.repository;

import com.brousse.model.DetailsCommande;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface DetailsCommandeRepository extends JpaRepository<DetailsCommande, Integer> {
    List<DetailsCommande> findByCommande_Id(Integer idCommande);
    List<DetailsCommande> findByBillet_Id(Integer idBillet);
    void deleteByCommande_IdAndBillet_Id(Integer idCommande, Integer idBillet);

    @Query("""
        select coalesce(sum(b.montantTotal), 0)
        from DetailsCommande dc
        join dc.billet b
        where dc.commande.id = :idCommande
    """)
    Optional<BigDecimal> sumMontantBilletsByCommande(Integer idCommande);

    List<DetailsCommande> findAllByCommande_Id(Integer idCommande);

    Optional<DetailsCommande> findFirstByBillet_Id(Integer idBillet);

    Optional<DetailsCommande> findTopByBillet_IdOrderByIdDesc(Integer idBillet);
}