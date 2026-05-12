package com.brousse.repository;

import com.brousse.model.Vehicule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VehiculeRepository extends JpaRepository<Vehicule, Integer> {

    // =========================
    // RECHERCHES DE BASE
    // =========================
    Optional<Vehicule> findByImmatriculation(String immatriculation);

    boolean existsByImmatriculation(String immatriculation);

    boolean existsByImmatriculationIgnoreCase(String immatriculation);

    List<Vehicule> findAllByOrderByImmatriculationAsc();

    List<Vehicule> findAllByOrderByIdAsc();

    // =========================
    // VÉHICULES DISPONIBLES
    // =========================
    @Query(value = """
        SELECT v.*
        FROM vehicule v
        LEFT JOIN LATERAL (
            SELECT sv.*
            FROM statut_vehicule sv
            WHERE sv.id_vehicule = v.id_vehicule
            ORDER BY sv.date_statut DESC
            LIMIT 1
        ) last_sv ON true
        LEFT JOIN vehicule_statut vs ON vs.id_vehicule_statut = last_sv.id_vehicule_statut
        WHERE COALESCE(LOWER(vs.libelle), 'disponible') = 'disponible';
    """, nativeQuery = true)
    List<Vehicule> findVehiculesDisponibles();

    // =========================
    // FILTRER PAR CATÉGORIE VIA PLACE
    // =========================
    // Si tu veux filtrer par code catégorie, il faut maintenant passer par Place
    // Voici un exemple JPQL (adapter si nécessaire)
    @Query("""
        SELECT DISTINCT p.vehicule
        FROM Place p
        WHERE LOWER(p.categorie.code) = LOWER(:codeCategorie)
        ORDER BY p.vehicule.immatriculation ASC
    """)
    List<Vehicule> findVehiculesByCategorieCode(@Param("codeCategorie") String codeCategorie);

}
