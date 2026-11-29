package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

@Entity @Getter @Setter
public class Devoir {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String titre;
    @Column(length = 2000)
    private String description;
    @ManyToOne private Matiere matiere;
    @ManyToOne private Classe classe;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateRemise;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate datePublication;
    @ManyToOne private Utilisateur auteur;   // enseignant qui a publié le devoir
}
