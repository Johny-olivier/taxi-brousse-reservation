package com.brousse.repository;

import com.brousse.model.Voyage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

public interface VoyageRepository extends JpaRepository<Voyage, Integer> {
    List<Voyage> findByDateDepartBetweenOrderByDateDepartAsc(LocalDateTime debut, LocalDateTime fin);

    List<Voyage> findByTrajet_IdOrderByDateDepartAsc(Integer idTrajet);

    List<Voyage> findByVehicule_IdOrderByDateDepartDesc(Integer idVehicule);

    List<Voyage> findByChauffeur_IdOrderByDateDepartDesc(Integer idChauffeur);
    @Query("""
        select (count(v) > 0)
        from Voyage v
        join v.trajet t
        where (t.gareDepart.id = :idGare or t.gareArrivee.id = :idGare)
          and (
              not exists (
                  select 1 from StatutVoyage sv0
                  where sv0.voyage.id = v.id
              )
              or exists (
                  select 1
                  from StatutVoyage sv
                  join sv.voyageStatut vst
                  where sv.voyage.id = v.id
                    and sv.dateStatut = (
                        select max(sv2.dateStatut)
                        from StatutVoyage sv2
                        where sv2.voyage.id = v.id
                    )
                    and lower(vst.libelle) not in (:terminaux)
              )
          )
        """)
    boolean existsVoyageNonTerminalPourGare(@Param("idGare") Integer idGare,
                                           @Param("terminaux") List<String> terminaux);
    
    List<Voyage> findByVehicule_IdAndDateDepartLessThanOrderByDateDepartDesc(Integer vehiculeId,
                                                                             LocalDateTime date,
                                                                             Pageable pageable);

    List<Voyage> findByVehicule_IdAndDateDepartGreaterThanOrderByDateDepartAsc(Integer vehiculeId,
                                                                               LocalDateTime date,
                                                                               Pageable pageable);

    List<Voyage> findByChauffeur_IdAndDateDepartLessThanOrderByDateDepartDesc(Integer chauffeurId,
                                                                              LocalDateTime date,
                                                                              Pageable pageable);

    List<Voyage> findByChauffeur_IdAndDateDepartGreaterThanOrderByDateDepartAsc(Integer chauffeurId,
                                                                                LocalDateTime date,
                                                                                Pageable pageable);

    @Query("""
        select v
        from Voyage v
        join v.voyageStatut vs
        where lower(vs.libelle) not in (:terminaux)
        order by v.dateDepart asc
    """)
    List<Voyage> findNonTermines(@Param("terminaux") List<String> terminaux);

    boolean existsByTrajet_Id(Integer idTrajet);

    @Query("""
        select (count(v) > 0)
        from Voyage v
        join v.voyageStatut vs
        where v.trajet.id = :idTrajet
        and lower(vs.libelle) not in (:terminaux)
    """)
    boolean existsVoyageNonTerminalPourTrajet(@Param("idTrajet") Integer idTrajet,
                                            @Param("terminaux") List<String> terminaux);

    @Query("""
        select v
        from Voyage v
        order by v.dateDepart desc
    """)
    List<Voyage> searchAll();

    @Query("""
        select v
        from Voyage v
        where v.trajet.id = :trajetId
        order by v.dateDepart desc
    """)
    List<Voyage> searchByTrajet(@Param("trajetId") Integer trajetId);

    @Query("""
        select v
        from Voyage v
        where v.dateDepart >= :dateDebut
          and v.dateDepart <= :dateFin
        order by v.dateDepart desc
    """)
    List<Voyage> searchByDates(@Param("dateDebut") LocalDateTime dateDebut,
                              @Param("dateFin") LocalDateTime dateFin);

    @Query("""
        select v
        from Voyage v
        where v.trajet.id = :trajetId
          and v.dateDepart >= :dateDebut
          and v.dateDepart <= :dateFin
        order by v.dateDepart desc
    """)
    List<Voyage> searchByTrajetAndDates(@Param("trajetId") Integer trajetId,
                                        @Param("dateDebut") LocalDateTime dateDebut,
                                        @Param("dateFin") LocalDateTime dateFin);


    List<Voyage> findByDateDepartGreaterThanEqualOrderByDateDepartDesc(LocalDateTime debut);
    List<Voyage> findByDateDepartLessThanEqualOrderByDateDepartDesc(LocalDateTime fin);

    List<Voyage> findByTrajet_IdAndDateDepartGreaterThanEqualOrderByDateDepartDesc(Integer trajetId, LocalDateTime debut);
    List<Voyage> findByTrajet_IdAndDateDepartLessThanEqualOrderByDateDepartDesc(Integer trajetId, LocalDateTime fin);

    @Query("""
        select v
        from Voyage v
        where (:trajetId is null or v.trajet.id = :trajetId)
        and (:dateDebut is null or v.dateDepart >= :dateDebut)
        and (:dateFin is null or v.dateDepart <= :dateFin)
        order by v.dateDepart desc
    """)
    List<Voyage> search(
            @Param("trajetId") Integer trajetId,
            @Param("dateDebut") LocalDateTime dateDebut,
            @Param("dateFin") LocalDateTime dateFin
    );

    List<Voyage> findAllByOrderByDateDepartDesc();

List<Voyage> findByTrajet_IdOrderByDateDepartDesc(Integer trajetId);

List<Voyage> findByDateDepartBetweenOrderByDateDepartDesc(LocalDateTime debut, LocalDateTime fin);

List<Voyage> findByTrajet_IdAndDateDepartBetweenOrderByDateDepartDesc(
        Integer trajetId, LocalDateTime debut, LocalDateTime fin
);

}