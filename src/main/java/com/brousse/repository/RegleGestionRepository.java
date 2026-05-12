package com.brousse.repository;

import com.brousse.model.RegleGestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RegleGestionRepository extends JpaRepository<RegleGestion, Integer> {
    Optional<RegleGestion> findByLibelle(String libelle);
    Optional<RegleGestion> findFirstByLibelle(String libelle);
}