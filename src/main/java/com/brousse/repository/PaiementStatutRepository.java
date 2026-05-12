package com.brousse.repository;

import com.brousse.model.PaiementStatut;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaiementStatutRepository extends JpaRepository<PaiementStatut, Integer> {
    Optional<PaiementStatut> findByLibelle(String libelle);
    Optional<PaiementStatut> findFirstByLibelleIgnoreCase(String libelle);
}