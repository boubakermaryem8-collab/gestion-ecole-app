package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Getter @Setter
public class Paiement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne private Eleve eleve;
    private double montant;
    private String mode;          // ESPECES, VIREMENT, MOBILE_MONEY
    private String libelle;       // ex : 1ère tranche
    private LocalDateTime datePaiement;
    private String anneeScolaire;
}
