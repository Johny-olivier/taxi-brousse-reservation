package com.brousse.repository;

import com.brousse.model.Unite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UniteRepository extends JpaRepository<Unite, Integer> {
    Optional<Unite> findByCode(String code);
    boolean existsByCode(String code);
}