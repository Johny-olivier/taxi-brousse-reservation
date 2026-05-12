package com.brousse.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "trajet")
public class Trajet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_trajet")
    private Integer id;

    @Column(name = "distance_km", nullable = false, precision = 15, scale = 2)
    private BigDecimal distanceKm;

    @Column(name = "duree_estimee_minutes", precision = 15, scale = 2)
    private BigDecimal dureeEstimeeMinutes;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_gare_arrivee", nullable = false)
    private Gare gareArrivee;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_gare_depart", nullable = false)
    private Gare gareDepart;

    @Column(name = "active", nullable = false)
    private Boolean active;
}