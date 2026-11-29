package com.ecole.controller;

import com.ecole.model.*;
import com.ecole.repository.*;
import com.ecole.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Saisie des absences (admin et enseignants). Elles alimentent les tableaux de bord. */
@Controller
@RequestMapping("/absences")
public class AbsenceController {
    private final AbsenceRepository repo;
    private final EleveRepository eleveRepo;
    private final JournalService journal;
    private final TenantService tenant;

    public AbsenceController(AbsenceRepository repo, EleveRepository eleveRepo, JournalService journal, TenantService tenant) {
        this.repo = repo; this.eleveRepo = eleveRepo; this.journal = journal; this.tenant = tenant;
    }

    @GetMapping
    public String liste(Model m) {
        Absence a = new Absence();
        a.setDateAbsence(EcheanceService.aujourdhui());
        m.addAttribute("absence", a);
        m.addAttribute("absences", repo.findTop100ByEleveEcoleOrderByDateAbsenceDesc(tenant.ecole()));
        m.addAttribute("eleves", eleveRepo.findByEcole(tenant.ecole()));
        return "absences";
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@ModelAttribute Absence absence, @RequestParam Long eleveId, RedirectAttributes ra) {
        Eleve e = eleveRepo.findById(eleveId).orElseThrow();
        tenant.verifier(e.getEcole());
        if (absence.getDateAbsence() == null) {
            ra.addFlashAttribute("erreur", "La date est obligatoire.");
            return "redirect:/absences";
        }
        absence.setId(null);
        absence.setEleve(e);
        repo.save(absence);
        journal.log("CREATION", "Absence " + e.getNom() + " " + absence.getDateAbsence());
        ra.addFlashAttribute("ok", "Absence enregistrée.");
        return "redirect:/absences";
    }

    @PostMapping("/{id}/justifier")
    public String justifier(@PathVariable Long id, RedirectAttributes ra) {
        Absence a = repo.findById(id).orElseThrow();
        tenant.verifier(a.getEleve().getEcole());
        a.setJustifiee(true);
        repo.save(a);
        ra.addFlashAttribute("ok", "Absence marquée comme justifiée.");
        return "redirect:/absences";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        tenant.verifier(repo.findById(id).orElseThrow().getEleve().getEcole());
        repo.deleteById(id);
        journal.log("SUPPRESSION", "Absence id=" + id);
        ra.addFlashAttribute("ok", "Absence supprimée.");
        return "redirect:/absences";
    }
}
