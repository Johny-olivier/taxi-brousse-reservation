package com.brousse.repository;

import com.brousse.model.StatutBillet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface StatutBilletRepository extends JpaRepository<StatutBillet, Integer> {
    List<StatutBillet> findByBillet_IdOrderByDateStatutDesc(Integer idBillet);
    List<StatutBillet> findByDateStatutBetweenOrderByDateStatutDesc(LocalDateTime debut, LocalDateTime fin);
}