package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Getter @Setter
public class Matiere {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    private double coefficient = 1;
    private String niveau;
    @ManyToOne private Ecole ecole;   // école (locataire) propriétaire de la donnée
}
