package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

@Entity @Getter @Setter
public class Eleve {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    private String prenom;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateNaissance;
    private String anneeScolaire = "2026-2027";
    private double scolariteTotale;        // montant annuel à payer
    @ManyToOne private Classe classe;
    @ManyToOne private Utilisateur parent;
    @ManyToOne private Utilisateur compte; // compte de connexion de l'élève (facultatif)
    @ManyToOne private Ecole ecole;   // école (locataire) propriétaire de la donnée
}
