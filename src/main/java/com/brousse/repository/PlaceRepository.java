package com.brousse.repository;

import com.brousse.model.Place;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlaceRepository extends JpaRepository<Place, Integer> {
    List<Place> findByVehicule_IdOrderByNumeroAsc(Integer idVehicule);
    Optional<Place> findByVehicule_IdAndNumero(Integer idVehicule, Integer numero);
    long countByVehicule_Id(Integer idVehicule);

    List<Place> findAllByVehicule_IdOrderByNumero(Integer vehiculeId);
}