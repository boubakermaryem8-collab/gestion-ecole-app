package com.ecole.service;

import com.ecole.model.*;
import com.ecole.repository.MessageRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
public class MessageService {
    private final MessageRepository repo;

    public MessageService(MessageRepository repo) { this.repo = repo; }

    public void envoyer(Utilisateur expediteur, Utilisateur destinataire, String objet, String corps, boolean annonce) {
        if (destinataire == null) return;
        Message m = new Message();
        m.setExpediteur(expediteur);
        m.setDestinataire(destinataire);
        m.setObjet(objet);
        m.setCorps(corps);
        m.setAnnonce(annonce);
        m.setDateEnvoi(LocalDateTime.now());
        repo.save(m);
    }
}
