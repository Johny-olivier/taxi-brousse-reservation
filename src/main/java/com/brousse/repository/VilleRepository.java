package com.brousse.repository;

import com.brousse.model.Ville;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VilleRepository extends JpaRepository<Ville, Integer> {
    Optional<Ville> findByLibelle(String libelle);

    List<Ville> findAllByOrderByLibelleAsc();

    boolean existsByLibelleIgnoreCase(String libelle);

    boolean existsByLibelleIgnoreCaseAndIdNot(String libelle, Integer id);
}