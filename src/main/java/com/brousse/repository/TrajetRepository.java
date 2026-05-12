package com.brousse.repository;

import com.brousse.model.Trajet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrajetRepository extends JpaRepository<Trajet, Integer> {
    List<Trajet> findByGareDepart_IdAndGareArrivee_Id(Integer idGareDepart, Integer idGareArrivee);

    List<Trajet> findAllByOrderByIdAsc();

    List<Trajet> findByActiveTrueOrderByIdAsc();

    boolean existsByGareDepart_IdOrGareArrivee_Id(Integer idGareDepart, Integer idGareArrivee);

    Trajet findFirstByGareDepart_IdAndGareArrivee_Id(Integer idDepart, Integer idArrivee);

    boolean existsByGareDepart_IdAndGareArrivee_IdAndIdNot(Integer idDepart, Integer idArrivee, Integer idNot);
}