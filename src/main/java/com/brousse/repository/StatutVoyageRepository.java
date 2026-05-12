package com.brousse.repository;

import com.brousse.model.StatutVoyage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface StatutVoyageRepository extends JpaRepository<StatutVoyage, Integer> {
    List<StatutVoyage> findByVoyage_IdOrderByDateStatutDesc(Integer idVoyage);
    List<StatutVoyage> findByDateStatutBetweenOrderByDateStatutDesc(LocalDateTime debut, LocalDateTime fin);
}