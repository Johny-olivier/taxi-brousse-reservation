package com.brousse.repository;

import com.brousse.model.Bagage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface BagageRepository extends JpaRepository<Bagage, Integer> {
    List<Bagage> findByBillet_Id(Integer idBillet);
    @Query("select coalesce(sum(b.poidsTotal), 0) from Bagage b where b.billet.id = :idBillet")
    Optional<BigDecimal> sumPoidsTotalByBillet(Integer idBillet);
    List<Bagage> findByBillet_IdOrderByIdAsc(Integer idBillet);
    Optional<Bagage> findFirstByBillet_Id(Integer idBillet);
}