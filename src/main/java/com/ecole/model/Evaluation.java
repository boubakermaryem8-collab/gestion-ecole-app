package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalTime;

/** Contrôle, devoir surveillé, examen ou oral de synthèse planifié pour une classe. */
@Entity @Getter @Setter
public class Evaluation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String titre;
    @Enumerated(EnumType.STRING)
    private TypeEvaluation typeEvaluation = TypeEvaluation.CONTROLE;
    @ManyToOne private Matiere matiere;
    @ManyToOne private Classe classe;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateEvaluation;
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime heureDebut;
    private int dureeMinutes = 60;
    private String salle;
    @Column(length = 2000)
    private String description;          // programme / consignes
    @ManyToOne private Utilisateur auteur;
}
