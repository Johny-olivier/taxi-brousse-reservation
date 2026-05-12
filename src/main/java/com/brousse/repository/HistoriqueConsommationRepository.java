package com.brousse.repository;

import com.brousse.model.HistoriqueConsommation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface HistoriqueConsommationRepository extends JpaRepository<HistoriqueConsommation, Integer> {
    List<HistoriqueConsommation> findByVehicule_IdOrderByDateConsoDesc(Integer idVehicule);
    List<HistoriqueConsommation> findByDateConsoBetweenOrderByDateConsoDesc(LocalDate debut, LocalDate fin);
}