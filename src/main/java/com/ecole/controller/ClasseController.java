package com.ecole.controller;

import com.ecole.model.Classe;
import com.ecole.repository.ClasseRepository;
import com.ecole.service.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/classes")
public class ClasseController {
    private final ClasseRepository repo;
    private final JournalService journal;
    private final TenantService tenant;

    public ClasseController(ClasseRepository repo, JournalService journal, TenantService tenant) {
        this.repo = repo; this.journal = journal; this.tenant = tenant;
    }

    private String page(Model m, Classe c) {
        m.addAttribute("classes", repo.findByEcole(tenant.ecole()));
        m.addAttribute("classe", c);
        return "classes";
    }

    @GetMapping
    public String liste(Model m) { return page(m, new Classe()); }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model m) {
        Classe c = repo.findById(id).orElseThrow();
        tenant.verifier(c.getEcole());
        return page(m, c);
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@ModelAttribute Classe classe, RedirectAttributes ra) {
        boolean nouveau = classe.getId() == null;
        if (!nouveau) tenant.verifier(repo.findById(classe.getId()).orElseThrow().getEcole());
        classe.setEcole(tenant.ecole());
        repo.save(classe);
        journal.log(nouveau ? "CREATION" : "MODIFICATION", "Classe " + classe.getNiveau() + " " + classe.getSection());
        ra.addFlashAttribute("ok", "Classe enregistrée.");
        return "redirect:/classes";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        tenant.verifier(repo.findById(id).orElseThrow().getEcole());
        try {
            repo.deleteById(id);
            journal.log("SUPPRESSION", "Classe id=" + id);
            ra.addFlashAttribute("ok", "Classe supprimée.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", "Suppression impossible : la classe contient des élèves ou des devoirs.");
        }
        return "redirect:/classes";
    }
}
