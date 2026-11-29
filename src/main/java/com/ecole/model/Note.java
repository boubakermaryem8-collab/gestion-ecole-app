package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Getter @Setter
public class Note {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne private Eleve eleve;
    @ManyToOne private Matiere matiere;
    private double valeur;                    // sur 20
    private String typeEval = "Contrôle continu";
    private int trimestre = 1;
    private String anneeScolaire = "2026-2027";
}
