package com.ecole.controller;

import com.ecole.model.*;
import com.ecole.repository.*;
import com.ecole.service.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.util.*;

/** Devoirs à faire : publiés par les enseignants / l'admin, consultables par élèves et parents de la classe. */
@Controller
@RequestMapping("/devoirs")
public class DevoirController {
    private final DevoirRepository repo;
    private final ClasseRepository classeRepo;
    private final MatiereRepository matiereRepo;
    private final EleveRepository eleveRepo;
    private final MessageService messages;
    private final CompteService compte;
    private final JournalService journal;
    private final EcheanceService echeances;
    private final TenantService tenant;

    public DevoirController(DevoirRepository repo, ClasseRepository classeRepo, MatiereRepository matiereRepo,
                            EleveRepository eleveRepo, MessageService messages, CompteService compte,
                            JournalService journal, EcheanceService echeances, TenantService tenant) {
        this.repo = repo; this.classeRepo = classeRepo; this.matiereRepo = matiereRepo;
        this.eleveRepo = eleveRepo; this.messages = messages; this.compte = compte;
        this.journal = journal; this.echeances = echeances; this.tenant = tenant;
    }

    private String page(Model m, Devoir d) {
        Utilisateur u = compte.courant();
        LocalDate auj = EcheanceService.aujourdhui();
        List<Classe> cl = echeances.classesVisibles(u);
        List<Devoir> tous = cl.isEmpty() ? new ArrayList<>() : new ArrayList<>(repo.findByClasseIn(cl));

        // À venir : du plus proche au plus lointain. Échus : du plus récent au plus ancien.
        List<Devoir> aVenir = tous.stream()
                .filter(x -> x.getDateRemise() != null && !x.getDateRemise().isBefore(auj))
                .sorted(Comparator.comparing(Devoir::getDateRemise)).toList();
        List<Devoir> echus = tous.stream()
                .filter(x -> x.getDateRemise() != null && x.getDateRemise().isBefore(auj))
                .sorted(Comparator.comparing(Devoir::getDateRemise).reversed()).toList();

        m.addAttribute("devoirsAVenir", aVenir);
        m.addAttribute("devoirsEchus", echus);
        m.addAttribute("devoir", d);
        m.addAttribute("classes", classeRepo.findByEcole(tenant.ecole()));
        m.addAttribute("matieres", matiereRepo.findByEcole(tenant.ecole()));
        m.addAttribute("aujourdhui", auj);
        m.addAttribute("admin", u.getRole() == Role.ADMIN);
        m.addAttribute("moiId", u.getId());
        return "devoirs";
    }

    @GetMapping
    public String liste(Model m) { return page(m, new Devoir()); }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model m) {
        Devoir d = repo.findById(id).orElseThrow();
        tenant.verifier(d.getClasse().getEcole());
        if (!echeances.peutModifier(compte.courant(), d.getAuteur())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return page(m, d);
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@ModelAttribute Devoir devoir, @RequestParam Long classeId,
                              @RequestParam Long matiereId, RedirectAttributes ra) {
        Utilisateur moi = compte.courant();
        boolean nouveau = devoir.getId() == null;

        if (devoir.getDateRemise() == null) {
            ra.addFlashAttribute("erreur", "La date de remise est obligatoire.");
            return "redirect:/devoirs";
        }
        if (nouveau) {
            if (devoir.getDateRemise().isBefore(EcheanceService.aujourdhui())) {
                ra.addFlashAttribute("erreur", "La date de remise ne peut pas être dans le passé.");
                return "redirect:/devoirs";
            }
            devoir.setAuteur(moi);
            devoir.setDatePublication(EcheanceService.aujourdhui());
        } else {
            Devoir ancien = repo.findById(devoir.getId()).orElseThrow();
            tenant.verifier(ancien.getClasse().getEcole());
            if (!echeances.peutModifier(moi, ancien.getAuteur())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            devoir.setAuteur(ancien.getAuteur());
            devoir.setDatePublication(ancien.getDatePublication());
        }

        Classe c = classeRepo.findById(classeId).orElseThrow();
        Matiere mat = matiereRepo.findById(matiereId).orElseThrow();
        tenant.verifier(c.getEcole());
        tenant.verifier(mat.getEcole());
        devoir.setClasse(c);
        devoir.setMatiere(mat);
        repo.save(devoir);
        journal.log(nouveau ? "CREATION" : "MODIFICATION", "Devoir " + devoir.getTitre());

        // Notification aux parents et élèves de la classe
        if (nouveau) {
            String corps = "Nouveau devoir : " + devoir.getTitre() + "\nMatière : " + devoir.getMatiere().getNom()
                    + "\nÀ rendre le : " + devoir.getDateRemise()
                    + (devoir.getDescription() == null ? "" : "\n" + devoir.getDescription());
            for (Eleve e : eleveRepo.findByClasse(c)) {
                messages.envoyer(moi, e.getParent(), "Nouveau devoir : " + devoir.getTitre(), corps, false);
                messages.envoyer(moi, e.getCompte(), "Nouveau devoir : " + devoir.getTitre(), corps, false);
            }
        }
        ra.addFlashAttribute("ok", "Devoir enregistré.");
        return "redirect:/devoirs";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        Devoir d = repo.findById(id).orElseThrow();
        tenant.verifier(d.getClasse().getEcole());
        if (!echeances.peutModifier(compte.courant(), d.getAuteur())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        try {
            repo.deleteById(id);
            journal.log("SUPPRESSION", "Devoir id=" + id);
            ra.addFlashAttribute("ok", "Devoir supprimé.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", "Suppression impossible.");
        }
        return "redirect:/devoirs";
    }
}
