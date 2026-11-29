package com.ecole.controller;

import com.ecole.model.*;
import com.ecole.repository.*;
import com.ecole.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;

/**
 * Messagerie : un message envoyé n'a PAS de route de modification ni de suppression (immuable).
 * Le destinataire peut seulement le masquer de sa boîte.
 */
@Controller
@RequestMapping("/messages")
public class MessageController {
    private final MessageRepository repo;
    private final UtilisateurRepository userRepo;
    private final MessageService service;
    private final CompteService compte;
    private final JournalService journal;
    private final TenantService tenant;

    public MessageController(MessageRepository repo, UtilisateurRepository userRepo, MessageService service,
                             CompteService compte, JournalService journal, TenantService tenant) {
        this.repo = repo; this.userRepo = userRepo; this.service = service;
        this.compte = compte; this.journal = journal; this.tenant = tenant;
    }

    /** Règles RBAC : qui peut écrire à qui. */
    private List<Role> autorises(Role r) {
        return switch (r) {
            case ADMIN -> List.of(Role.PARENT, Role.ELEVE, Role.ENSEIGNANT, Role.DIRECTEUR);
            case DIRECTEUR -> List.of(Role.PARENT, Role.ENSEIGNANT, Role.ADMIN);
            case ENSEIGNANT, COMPTABLE -> List.of(Role.PARENT);
            case PARENT -> List.of(Role.ENSEIGNANT, Role.ADMIN, Role.DIRECTEUR);
            case ELEVE -> List.of(Role.ADMIN);
        };
    }

    @GetMapping
    public String recus(Model m) {
        m.addAttribute("titre", "Boîte de réception");
        m.addAttribute("recus", true);
        m.addAttribute("messages", repo.findByDestinataireAndMasqueDestinataireFalseOrderByDateEnvoiDesc(compte.courant()));
        return "messages";
    }

    @GetMapping("/envoyes")
    public String envoyes(Model m) {
        m.addAttribute("titre", "Messages envoyés");
        m.addAttribute("recus", false);
        m.addAttribute("messages", repo.findByExpediteurOrderByDateEnvoiDesc(compte.courant()));
        return "messages";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model m) {
        m.addAttribute("destinataires", userRepo.findByEcoleAndRoleIn(tenant.ecole(), autorises(compte.courant().getRole())));
        return "message-nouveau";
    }

    @PostMapping("/envoyer")
    public String envoyer(@RequestParam Long destinataireId, @RequestParam String objet,
                          @RequestParam String corps, RedirectAttributes ra) {
        Utilisateur moi = compte.courant();
        Utilisateur dest = userRepo.findById(destinataireId).orElseThrow();
        tenant.verifier(dest.getEcole());
        if (!autorises(moi.getRole()).contains(dest.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Destinataire non autorisé");
        }
        service.envoyer(moi, dest, objet, corps, false);
        ra.addFlashAttribute("ok", "Message envoyé.");
        return "redirect:/messages/envoyes";
    }

    @PostMapping("/annonce")
    public String annonce(@RequestParam String cible, @RequestParam String objet,
                          @RequestParam String corps, RedirectAttributes ra) {
        Utilisateur moi = compte.courant();
        List<Utilisateur> cibles = cible.equals("TOUS") ? userRepo.findByEcole(tenant.ecole())
                : userRepo.findByEcoleAndRole(tenant.ecole(), Role.valueOf(cible));
        for (Utilisateur u : cibles) {
            if (!u.getId().equals(moi.getId())) service.envoyer(moi, u, objet, corps, true);
        }
        journal.log("ANNONCE", objet + " -> " + cible);
        ra.addFlashAttribute("ok", "Annonce publiée.");
        return "redirect:/messages/envoyes";
    }

    @PostMapping("/{id}/masquer")
    public String masquer(@PathVariable Long id) {
        Message msg = repo.findById(id).orElseThrow();
        if (msg.getDestinataire().getId().equals(compte.courant().getId())) {
            msg.setMasqueDestinataire(true);   // suppression logique côté destinataire
            repo.save(msg);
        }
        return "redirect:/messages";
    }
}
