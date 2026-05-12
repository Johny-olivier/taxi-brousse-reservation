package com.brousse.repository;

import com.brousse.model.VehiculeStatut;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VehiculeStatutRepository extends JpaRepository<VehiculeStatut, Integer> {
    Optional<VehiculeStatut> findByLibelle(String libelle);

    Optional<VehiculeStatut> findByLibelleIgnoreCase(String libelle);
}