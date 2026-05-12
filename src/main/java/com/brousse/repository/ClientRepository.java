package com.brousse.repository;

import com.brousse.model.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface ClientRepository extends JpaRepository<Client, Integer>, JpaSpecificationExecutor<Client> {
    List<Client> findByNomContainingIgnoreCaseOrPrenomContainingIgnoreCaseOrderByNomAsc(String nom, String prenom);
    List<Client> findByTelephoneContainingOrderByNomAsc(String telephone);
}