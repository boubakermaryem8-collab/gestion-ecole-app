package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Getter @Setter
public class Utilisateur {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    @Column(unique = true)
    private String email;
    private String motDePasse;
    @Enumerated(EnumType.STRING)
    private Role role;
    @ManyToOne private Ecole ecole;   // école (locataire) propriétaire de la donnée
}
