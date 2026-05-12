package com.brousse.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "tarif")
public class Tarif {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tarif")
    private Integer id;

    @Column(name = "date_tarif", nullable = false)
    private LocalDate dateTarif;

    @Column(name = "tarif", nullable = false, precision = 15, scale = 2)
    private BigDecimal tarif;

    @Column(name = "tarif_surplus_bagage", precision = 15, scale = 2)
    private BigDecimal tarifSurplusBagage;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_categorie", nullable = false)
    private Categorie categorie;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_trajet", nullable = false)
    private Trajet trajet;
}