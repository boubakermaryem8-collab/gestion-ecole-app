package com.ecole.service;

import com.ecole.model.Journal;
import com.ecole.repository.JournalRepository;
import com.ecole.repository.UtilisateurRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

/** Journalise les créations / modifications / suppressions. */
@Service
public class JournalService {
    private final JournalRepository repo;
    private final UtilisateurRepository users;

    public JournalService(JournalRepository repo, UtilisateurRepository users) { this.repo = repo; this.users = users; }

    public void log(String action, String detail) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        Journal j = new Journal();
        j.setUtilisateur(a != null ? a.getName() : "système");
        if (a != null) users.findByEmail(a.getName()).ifPresent(u -> j.setEcole(u.getEcole()));
        j.setAction(action);
        j.setDetail(detail);
        j.setDateAction(LocalDateTime.now());
        repo.save(j);
    }
}
