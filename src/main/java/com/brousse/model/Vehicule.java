package com.brousse.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(
        name = "vehicule",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_vehicule_immatriculation",
                columnNames = "immatriculation"
        )
)
public class Vehicule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_vehicule")
    private Integer id;

    @Column(name = "immatriculation", nullable = false, length = 50)
    private String immatriculation;

    @Column(name = "consommation_l_100km", precision = 15, scale = 2)
    private BigDecimal consommationL100km;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_vehicule_modele", nullable = false)
    private VehiculeModele vehiculeModele;
}
