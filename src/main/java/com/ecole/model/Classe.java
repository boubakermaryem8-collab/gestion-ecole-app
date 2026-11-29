package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Getter @Setter
public class Classe {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String niveau;      // CP, CE1...
    private String section;     // A, B...
    private int capacite = 25;
    private String anneeScolaire = "2026-2027";
    @ManyToOne private Ecole ecole;   // école (locataire) propriétaire de la donnée
}
