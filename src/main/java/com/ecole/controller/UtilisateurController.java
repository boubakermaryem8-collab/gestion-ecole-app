package com.ecole.controller;

import com.ecole.model.*;
import com.ecole.repository.UtilisateurRepository;
import com.ecole.service.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Gestion des comptes de SON école : directeur, enseignants, parents, élèves, comptables, admins. */
@Controller
@RequestMapping("/utilisateurs")
public class UtilisateurController {
    private final UtilisateurRepository repo;
    private final PasswordEncoder encoder;
    private final JournalService journal;
    private final TenantService tenant;

    public UtilisateurController(UtilisateurRepository repo, PasswordEncoder encoder, JournalService journal,
                                 TenantService tenant) {
        this.repo = repo; this.encoder = encoder; this.journal = journal; this.tenant = tenant;
    }

    private String page(Model m, Utilisateur u) {
        m.addAttribute("utilisateurs", repo.findByEcole(tenant.ecole()));
        m.addAttribute("utilisateur", u);
        m.addAttribute("roles", Role.values());
        return "utilisateurs";
    }

    @GetMapping
    public String liste(Model m) { return page(m, new Utilisateur()); }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model m) {
        Utilisateur u = repo.findById(id).orElseThrow();
        tenant.verifier(u.getEcole());
        return page(m, u);
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@ModelAttribute Utilisateur utilisateur, RedirectAttributes ra) {
        boolean nouveau = utilisateur.getId() == null;
        Utilisateur ancien = nouveau ? null : repo.findById(utilisateur.getId()).orElseThrow();
        if (ancien != null) tenant.verifier(ancien.getEcole());

        String mdp = utilisateur.getMotDePasse();
        if (mdp == null || mdp.isBlank()) {
            if (nouveau) {
                ra.addFlashAttribute("erreur", "Le mot de passe est obligatoire.");
                return "redirect:/utilisateurs";
            }
            utilisateur.setMotDePasse(ancien.getMotDePasse()); // inchangé
        } else {
            utilisateur.setMotDePasse(encoder.encode(mdp));
        }
        utilisateur.setEcole(tenant.ecole());
        try {
            repo.save(utilisateur);
            journal.log(nouveau ? "CREATION" : "MODIFICATION", "Utilisateur " + utilisateur.getEmail());
            ra.addFlashAttribute("ok", "Utilisateur enregistré.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", "Cet e-mail existe déjà.");
        }
        return "redirect:/utilisateurs";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        Utilisateur u = repo.findById(id).orElseThrow();
        tenant.verifier(u.getEcole());
        if (u.getId().equals(tenant.moi().getId())) {
            ra.addFlashAttribute("erreur", "Vous ne pouvez pas supprimer votre propre compte.");
            return "redirect:/utilisateurs";
        }
        try {
            repo.deleteById(id);
            journal.log("SUPPRESSION", "Utilisateur id=" + id);
            ra.addFlashAttribute("ok", "Utilisateur supprimé.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", "Suppression impossible : cet utilisateur est lié à des élèves ou des messages.");
        }
        return "redirect:/utilisateurs";
    }
}
