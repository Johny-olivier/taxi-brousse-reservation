package com.brousse.repository;

import com.brousse.model.Categorie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategorieRepository extends JpaRepository<Categorie, Integer> {
    Optional<Categorie> findByCode(String code);
    boolean existsByCode(String code);
    List<Categorie> findAllByOrderByOrdreAsc();
    List<Categorie> findByActiveTrueOrderByOrdreAsc();
}