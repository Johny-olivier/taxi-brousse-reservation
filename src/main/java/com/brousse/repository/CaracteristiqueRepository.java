package com.brousse.repository;

import com.brousse.model.Caracteristique;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CaracteristiqueRepository extends JpaRepository<Caracteristique, Integer> {
    Optional<Caracteristique> findByLibelle(String libelle);
}