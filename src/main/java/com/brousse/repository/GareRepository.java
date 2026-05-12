package com.brousse.repository;

import com.brousse.model.Gare;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GareRepository extends JpaRepository<Gare, Integer> {
    List<Gare> findAllByOrderByNomAsc();
    List<Gare> findByActiveTrueOrderByNomAsc();
    List<Gare> findByVille_LibelleIgnoreCaseOrderByNomAsc(String libelleVille);
    boolean existsByNomIgnoreCaseAndVille_Id(String nom, Integer idVille);
    boolean existsByNomIgnoreCaseAndVille_IdAndIdNot(String nom, Integer idVille, Integer id);
}