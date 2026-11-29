package com.ecole.controller;

import com.ecole.model.Matiere;
import com.ecole.repository.MatiereRepository;
import com.ecole.service.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/matieres")
public class MatiereController {
    private final MatiereRepository repo;
    private final JournalService journal;
    private final TenantService tenant;

    public MatiereController(MatiereRepository repo, JournalService journal, TenantService tenant) {
        this.repo = repo; this.journal = journal; this.tenant = tenant;
    }

    private String page(Model m, Matiere x) {
        m.addAttribute("matieres", repo.findByEcole(tenant.ecole()));
        m.addAttribute("matiere", x);
        return "matieres";
    }

    @GetMapping
    public String liste(Model m) { return page(m, new Matiere()); }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model m) {
        Matiere x = repo.findById(id).orElseThrow();
        tenant.verifier(x.getEcole());
        return page(m, x);
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@ModelAttribute Matiere matiere, RedirectAttributes ra) {
        boolean nouveau = matiere.getId() == null;
        if (!nouveau) tenant.verifier(repo.findById(matiere.getId()).orElseThrow().getEcole());
        matiere.setEcole(tenant.ecole());
        repo.save(matiere);
        journal.log(nouveau ? "CREATION" : "MODIFICATION", "Matière " + matiere.getNom());
        ra.addFlashAttribute("ok", "Matière enregistrée.");
        return "redirect:/matieres";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        tenant.verifier(repo.findById(id).orElseThrow().getEcole());
        try {
            repo.deleteById(id);
            journal.log("SUPPRESSION", "Matière id=" + id);
            ra.addFlashAttribute("ok", "Matière supprimée.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", "Suppression impossible : des notes ou des devoirs utilisent cette matière.");
        }
        return "redirect:/matieres";
    }
}
