package com.brousse.repository;

import com.brousse.model.Chauffeur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChauffeurRepository extends JpaRepository<Chauffeur, Integer> {
    List<Chauffeur> findByNomContainingIgnoreCaseOrPrenomContainingIgnoreCaseOrderByNomAsc(String nom, String prenom);
    List<Chauffeur> findByTelephoneContainingOrderByNomAsc(String telephone);
}