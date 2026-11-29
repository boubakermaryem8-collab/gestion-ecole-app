package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

/** Un message envoyé n'est jamais modifié ni supprimé (seul le destinataire peut le masquer). */
@Entity @Getter @Setter
public class Message {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne private Utilisateur expediteur;
    @ManyToOne private Utilisateur destinataire;
    private String objet;
    @Column(length = 4000)
    private String corps;
    private LocalDateTime dateEnvoi;
    private boolean annonce;
    private boolean masqueDestinataire;
}
