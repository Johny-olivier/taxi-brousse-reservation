package com.brousse.repository;

import com.brousse.model.BilletStatut;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BilletStatutRepository extends JpaRepository<BilletStatut, Integer> {
    Optional<BilletStatut> findByLibelle(String libelle);
}