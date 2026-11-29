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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/paiements")
public class PaiementController {
    private final PaiementRepository repo;
    private final EleveRepository eleveRepo;
    private final CalculService calcul;
    private final MessageService messages;
    private final CompteService compte;
    private final JournalService journal;
    private final TenantService tenant;

    public PaiementController(PaiementRepository repo, EleveRepository eleveRepo, CalculService calcul,
                              MessageService messages, CompteService compte, JournalService journal,
                              TenantService tenant) {
        this.repo = repo; this.eleveRepo = eleveRepo; this.calcul = calcul;
        this.messages = messages; this.compte = compte; this.journal = journal; this.tenant = tenant;
    }

    private String page(Model m, Paiement p) {
        m.addAttribute("paiements", repo.findByEleveEcole(tenant.ecole()));
        m.addAttribute("paiement", p);
        m.addAttribute("eleves", eleveRepo.findByEcole(tenant.ecole()));
        m.addAttribute("modes", List.of("ESPECES", "VIREMENT", "MOBILE_MONEY"));
        return "paiements";
    }

    @GetMapping
    public String liste(Model m) { return page(m, new Paiement()); }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model m) {
        Paiement p = repo.findById(id).orElseThrow();
        tenant.verifier(p.getEleve().getEcole());
        return page(m, p);
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@RequestParam(required = false) Long id, @RequestParam Long eleveId,
                              @RequestParam double montant, @RequestParam String mode,
                              @RequestParam(required = false) String libelle, RedirectAttributes ra) {
        Eleve e = eleveRepo.findById(eleveId).orElseThrow();
        tenant.verifier(e.getEcole());
        boolean nouveau = id == null;
        Paiement p = nouveau ? new Paiement() : repo.findById(id).orElseThrow();
        if (!nouveau) tenant.verifier(p.getEleve().getEcole());
        p.setEleve(e);
        p.setMontant(montant);
        p.setMode(mode);
        p.setLibelle(libelle);
        p.setAnneeScolaire(e.getAnneeScolaire());
        if (nouveau) p.setDatePaiement(LocalDateTime.now());
        repo.save(p);
        journal.log(nouveau ? "CREATION" : "MODIFICATION", "Paiement " + montant + " DT, élève " + e.getNom());

        // Message automatique au parent (cahier des charges, chap. 8.2)
        if (nouveau && e.getParent() != null) {
            String corps = String.format(Locale.FRANCE,
                "Montant payé : %.2f DT\nDate : %s\nMode : %s\nSolde restant : %.2f DT\nReçu : /paiements/%d/recu",
                montant, p.getDatePaiement().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                mode, calcul.solde(e), p.getId());
            messages.envoyer(compte.courant(), e.getParent(),
                "Paiement reçu pour " + e.getPrenom() + " " + e.getNom(), corps, false);
            journal.log("NOTIFICATION", "Message de paiement envoyé à " + e.getParent().getEmail());
        }
        ra.addFlashAttribute("ok", "Paiement enregistré" + (nouveau ? " et parent notifié." : "."));
        return "redirect:/paiements";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        tenant.verifier(repo.findById(id).orElseThrow().getEleve().getEcole());
        repo.deleteById(id);
        journal.log("SUPPRESSION", "Paiement id=" + id);
        ra.addFlashAttribute("ok", "Paiement supprimé.");
        return "redirect:/paiements";
    }

    @GetMapping("/{id}/recu")
    public String recu(@PathVariable Long id, Model m) {
        Paiement p = repo.findById(id).orElseThrow();
        Utilisateur moi = compte.courant();
        tenant.verifier(p.getEleve().getEcole());
        if (moi.getRole() == Role.PARENT
                && (p.getEleve().getParent() == null || !p.getEleve().getParent().getId().equals(moi.getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        m.addAttribute("paiement", p);
        m.addAttribute("solde", calcul.solde(p.getEleve()));
        return "recu";
    }
}
