package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Getter @Setter
public class Journal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String utilisateur;
    private String action;
    private String detail;
    private LocalDateTime dateAction;
    @ManyToOne private Ecole ecole;   // école (locataire) propriétaire de la donnée
}
