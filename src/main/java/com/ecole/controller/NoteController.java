package com.ecole.controller;

import com.ecole.model.*;
import com.ecole.repository.*;
import com.ecole.service.CalculService;
import com.ecole.service.JournalService;
import com.ecole.service.TenantService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;

@Controller
@RequestMapping("/notes")
public class NoteController {
    private final NoteRepository repo;
    private final EleveRepository eleveRepo;
    private final MatiereRepository matiereRepo;
    private final CalculService calcul;
    private final JournalService journal;
    private final TenantService tenant;

    public NoteController(NoteRepository repo, EleveRepository eleveRepo, MatiereRepository matiereRepo,
                          CalculService calcul, JournalService journal, TenantService tenant) {
        this.repo = repo; this.eleveRepo = eleveRepo; this.matiereRepo = matiereRepo;
        this.calcul = calcul; this.journal = journal; this.tenant = tenant;
    }

    private String page(Model m, Note n) {
        m.addAttribute("notes", repo.findByEleveEcole(tenant.ecole()));
        m.addAttribute("note", n);
        m.addAttribute("eleves", eleveRepo.findByEcole(tenant.ecole()));
        m.addAttribute("matieres", matiereRepo.findByEcole(tenant.ecole()));
        m.addAttribute("types", List.of("Contrôle continu", "Examen trimestriel"));
        return "notes";
    }

    @GetMapping
    public String liste(Model m) { return page(m, new Note()); }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model m) {
        Note n = repo.findById(id).orElseThrow();
        tenant.verifier(n.getEleve().getEcole());
        return page(m, n);
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@ModelAttribute Note note, @RequestParam Long eleveId, @RequestParam Long matiereId,
                              RedirectAttributes ra) {
        if (note.getValeur() < 0 || note.getValeur() > 20) {
            ra.addFlashAttribute("erreur", "La note doit être comprise entre 0 et 20.");
            return "redirect:/notes";
        }
        boolean nouveau = note.getId() == null;
        if (!nouveau) tenant.verifier(repo.findById(note.getId()).orElseThrow().getEleve().getEcole());
        Eleve e = eleveRepo.findById(eleveId).orElseThrow();
        Matiere mat = matiereRepo.findById(matiereId).orElseThrow();
        tenant.verifier(e.getEcole());
        tenant.verifier(mat.getEcole());
        note.setEleve(e);
        note.setMatiere(mat);
        repo.save(note);
        journal.log(nouveau ? "CREATION" : "MODIFICATION", "Note " + note.getValeur() + " élève " + e.getNom());
        ra.addFlashAttribute("ok", "Note enregistrée.");
        return "redirect:/notes";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        tenant.verifier(repo.findById(id).orElseThrow().getEleve().getEcole());
        repo.deleteById(id);
        journal.log("SUPPRESSION", "Note id=" + id);
        ra.addFlashAttribute("ok", "Note supprimée.");
        return "redirect:/notes";
    }

    @GetMapping("/bulletin/{eleveId}")
    public String bulletin(@PathVariable Long eleveId, Model m) {
        Eleve e = eleveRepo.findById(eleveId).orElseThrow();
        tenant.verifier(e.getEcole());
        var lignes = calcul.bulletin(e);
        m.addAttribute("eleve", e);
        m.addAttribute("lignes", lignes);
        m.addAttribute("generale", calcul.moyenneGenerale(lignes));
        return "bulletin";
    }
}
