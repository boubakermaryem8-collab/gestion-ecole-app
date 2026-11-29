package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Un établissement scolaire (locataire). Toutes les données sont rattachées à une école. */
@Entity @Getter @Setter
public class Ecole {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    private String ville;
}
