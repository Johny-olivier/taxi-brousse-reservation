package com.brousse.repository;

import com.brousse.model.StatutVehicule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface StatutVehiculeRepository extends JpaRepository<StatutVehicule, Integer> {
    List<StatutVehicule> findByVehicule_IdOrderByDateStatutDesc(Integer idVehicule);

    List<StatutVehicule> findByDateStatutBetweenOrderByDateStatutDesc(LocalDate debut, LocalDate fin);


    StatutVehicule findFirstByVehicule_IdOrderByDateStatutDescIdDesc(Integer vehiculeId);

    List<StatutVehicule> findByVehicule_IdOrderByDateStatutDescIdDesc(Integer idVehicule);
}
