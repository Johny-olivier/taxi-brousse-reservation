package com.brousse.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "statut_voyage")
public class StatutVoyage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_statut_voyage")
    private Integer id;

    @Column(name = "date_statut", nullable = false)
    private LocalDateTime dateStatut;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_voyage_statut", nullable = false)
    private VoyageStatut voyageStatut;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_voyage", nullable = false)
    private Voyage voyage;
}