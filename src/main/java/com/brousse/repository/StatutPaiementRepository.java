package com.brousse.repository;

import com.brousse.model.StatutPaiement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface StatutPaiementRepository extends JpaRepository<StatutPaiement, Integer> {
    List<StatutPaiement> findByPaiement_IdOrderByDateStatutDesc(Integer idPaiement);
    List<StatutPaiement> findByDateStatutBetweenOrderByDateStatutDesc(LocalDateTime debut, LocalDateTime fin);
}