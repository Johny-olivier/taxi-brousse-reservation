package com.brousse.repository;

import com.brousse.model.VoyageStatut;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VoyageStatutRepository extends JpaRepository<VoyageStatut, Integer> {
    Optional<VoyageStatut> findByLibelle(String libelle);
}