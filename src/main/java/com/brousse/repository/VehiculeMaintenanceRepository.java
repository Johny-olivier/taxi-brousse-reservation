package com.brousse.repository;

import com.brousse.model.VehiculeMaintenance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface VehiculeMaintenanceRepository extends JpaRepository<VehiculeMaintenance, Integer> {
    List<VehiculeMaintenance> findByVehicule_IdOrderByDateMaintenanceDesc(Integer idVehicule);
    List<VehiculeMaintenance> findByDateMaintenanceBetweenOrderByDateMaintenanceDesc(LocalDateTime debut, LocalDateTime fin);
}