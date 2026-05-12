package com.brousse.repository;

import com.brousse.model.MethodePaiement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MethodePaiementRepository extends JpaRepository<MethodePaiement, Integer> {
    Optional<MethodePaiement> findByLibelle(String libelle);
}