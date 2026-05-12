package com.brousse.repository;

import com.brousse.model.Commande;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface CommandeRepository extends JpaRepository<Commande, Integer> {
    List<Commande> findByClient_IdOrderByDateDesc(Integer idClient);
    List<Commande> findByDateBetweenOrderByDateDesc(LocalDateTime debut, LocalDateTime fin);
}