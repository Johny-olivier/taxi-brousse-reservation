package com.brousse.repository;

import com.brousse.model.VehiculeModele;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VehiculeModeleRepository extends JpaRepository<VehiculeModele, Integer> {
    List<VehiculeModele> findByMarqueIgnoreCaseOrderByModeleAsc(String marque);
}