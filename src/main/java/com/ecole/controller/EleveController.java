package com.ecole.controller;

import com.ecole.model.*;
import com.ecole.repository.*;
import com.ecole.service.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/eleves")
public class EleveController {
    private final EleveRepository repo;
    private final ClasseRepository classeRepo;
    private final UtilisateurRepository userRepo;
    private final JournalService journal;
    private final TenantService tenant;

    public EleveController(EleveRepository repo, ClasseRepository classeRepo, UtilisateurRepository userRepo,
                           JournalService journal, TenantService tenant) {
        this.repo = repo; this.classeRepo = classeRepo; this.userRepo = userRepo;
        this.journal = journal; this.tenant = tenant;
    }

    private String page(Model m, Eleve e) {
        Ecole ecole = tenant.ecole();
        m.addAttribute("eleves", repo.findByEcole(ecole));
        m.addAttribute("eleve", e);
        m.addAttribute("classes", classeRepo.findByEcole(ecole));
        m.addAttribute("parents", userRepo.findByEcoleAndRole(ecole, Role.PARENT));
        m.addAttribute("comptes", userRepo.findByEcoleAndRole(ecole, Role.ELEVE));
        return "eleves";
    }

    @GetMapping
    public String liste(Model m) { return page(m, new Eleve()); }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model m) {
        Eleve e = repo.findById(id).orElseThrow();
        tenant.verifier(e.getEcole());
        return page(m, e);
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@ModelAttribute Eleve eleve,
                              @RequestParam(required = false) Long classeId,
                              @RequestParam(required = false) Long parentId,
                              @RequestParam(required = false) Long compteId,
                              RedirectAttributes ra) {
        boolean nouveau = eleve.getId() == null;
        if (!nouveau) tenant.verifier(repo.findById(eleve.getId()).orElseThrow().getEcole());

        Classe c = classeId == null ? null : classeRepo.findById(classeId).orElse(null);
        Utilisateur parent = parentId == null ? null : userRepo.findById(parentId).orElse(null);
        Utilisateur compte = compteId == null ? null : userRepo.findById(compteId).orElse(null);
        // Tout ce qu'on rattache à l'élève doit appartenir à la même école
        if (c != null) tenant.verifier(c.getEcole());
        if (parent != null) tenant.verifier(parent.getEcole());
        if (compte != null) tenant.verifier(compte.getEcole());

        // Contrôle des effectifs
        if (c != null && nouveau && repo.countByClasse(c) >= c.getCapacite()) {
            ra.addFlashAttribute("erreur", "La classe " + c.getNiveau() + " " + c.getSection() + " est pleine.");
            return "redirect:/eleves";
        }
        eleve.setEcole(tenant.ecole());
        eleve.setClasse(c);
        eleve.setParent(parent);
        eleve.setCompte(compte);
        repo.save(eleve);
        journal.log(nouveau ? "CREATION" : "MODIFICATION", "Élève " + eleve.getPrenom() + " " + eleve.getNom());
        ra.addFlashAttribute("ok", "Élève enregistré.");
        return "redirect:/eleves";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        tenant.verifier(repo.findById(id).orElseThrow().getEcole());
        try {
            repo.deleteById(id);
            journal.log("SUPPRESSION", "Élève id=" + id);
            ra.addFlashAttribute("ok", "Élève supprimé.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", "Suppression impossible : l'élève a des notes, absences ou paiements.");
        }
        return "redirect:/eleves";
    }
}
