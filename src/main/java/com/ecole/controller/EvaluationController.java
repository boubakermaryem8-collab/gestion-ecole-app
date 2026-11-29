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
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Contrôles, devoirs surveillés, examens et oraux de synthèse. */
@Controller
@RequestMapping("/evaluations")
public class EvaluationController {
    private final EvaluationRepository repo;
    private final ClasseRepository classeRepo;
    private final MatiereRepository matiereRepo;
    private final EleveRepository eleveRepo;
    private final MessageService messages;
    private final CompteService compte;
    private final JournalService journal;
    private final EcheanceService echeances;
    private final TenantService tenant;

    public EvaluationController(EvaluationRepository repo, ClasseRepository classeRepo, MatiereRepository matiereRepo,
                                EleveRepository eleveRepo, MessageService messages, CompteService compte,
                                JournalService journal, EcheanceService echeances, TenantService tenant) {
        this.repo = repo; this.classeRepo = classeRepo; this.matiereRepo = matiereRepo;
        this.eleveRepo = eleveRepo; this.messages = messages; this.compte = compte;
        this.journal = journal; this.echeances = echeances; this.tenant = tenant;
    }

    private String page(Model m, Evaluation ev) {
        Utilisateur u = compte.courant();
        LocalDate auj = EcheanceService.aujourdhui();
        List<Classe> cl = echeances.classesVisibles(u);
        List<Evaluation> tous = cl.isEmpty() ? new ArrayList<>() : new ArrayList<>(repo.findByClasseIn(cl));

        List<Evaluation> aVenir = tous.stream()
                .filter(x -> x.getDateEvaluation() != null && !x.getDateEvaluation().isBefore(auj))
                .sorted(Comparator.comparing(Evaluation::getDateEvaluation)
                        .thenComparing(Evaluation::getHeureDebut, Comparator.nullsFirst(Comparator.<LocalTime>naturalOrder())))
                .toList();
        List<Evaluation> passees = tous.stream()
                .filter(x -> x.getDateEvaluation() != null && x.getDateEvaluation().isBefore(auj))
                .sorted(Comparator.comparing(Evaluation::getDateEvaluation).reversed()).toList();

        m.addAttribute("evalsAVenir", aVenir);
        m.addAttribute("evalsPassees", passees);
        m.addAttribute("evaluation", ev);
        m.addAttribute("types", TypeEvaluation.values());
        m.addAttribute("classes", classeRepo.findByEcole(tenant.ecole()));
        m.addAttribute("matieres", matiereRepo.findByEcole(tenant.ecole()));
        m.addAttribute("admin", u.getRole() == Role.ADMIN);
        m.addAttribute("moiId", u.getId());
        return "evaluations";
    }

    @GetMapping
    public String liste(Model m) { return page(m, new Evaluation()); }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model m) {
        Evaluation ev = repo.findById(id).orElseThrow();
        tenant.verifier(ev.getClasse().getEcole());
        if (!echeances.peutModifier(compte.courant(), ev.getAuteur())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return page(m, ev);
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@ModelAttribute Evaluation evaluation, @RequestParam Long classeId,
                              @RequestParam Long matiereId, RedirectAttributes ra) {
        Utilisateur moi = compte.courant();
        boolean nouveau = evaluation.getId() == null;

        if (evaluation.getDateEvaluation() == null || evaluation.getTypeEvaluation() == null) {
            ra.addFlashAttribute("erreur", "Le type et la date sont obligatoires.");
            return "redirect:/evaluations";
        }
        if (evaluation.getDureeMinutes() < 5 || evaluation.getDureeMinutes() > 480) {
            ra.addFlashAttribute("erreur", "La durée doit être comprise entre 5 et 480 minutes.");
            return "redirect:/evaluations";
        }
        if (nouveau) {
            evaluation.setAuteur(moi);
        } else {
            Evaluation ancien = repo.findById(evaluation.getId()).orElseThrow();
            tenant.verifier(ancien.getClasse().getEcole());
            if (!echeances.peutModifier(moi, ancien.getAuteur())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            evaluation.setAuteur(ancien.getAuteur());
        }

        Classe c = classeRepo.findById(classeId).orElseThrow();
        Matiere mat = matiereRepo.findById(matiereId).orElseThrow();
        tenant.verifier(c.getEcole());
        tenant.verifier(mat.getEcole());
        evaluation.setClasse(c);
        evaluation.setMatiere(mat);

        // Avertissement (non bloquant) : plusieurs évaluations le même jour pour la même classe
        long autres = repo.findByClasseAndDateEvaluation(c, evaluation.getDateEvaluation()).stream()
                .filter(x -> !x.getId().equals(evaluation.getId())).count();

        repo.save(evaluation);
        journal.log(nouveau ? "CREATION" : "MODIFICATION",
                evaluation.getTypeEvaluation().getLabel() + " " + evaluation.getTitre());

        // Notification aux parents et élèves de la classe
        if (nouveau) {
            String quand = evaluation.getDateEvaluation().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + (evaluation.getHeureDebut() != null ? " à " + evaluation.getHeureDebut() : "");
            String corps = evaluation.getTypeEvaluation().getLabel() + " : " + evaluation.getTitre()
                    + "\nMatière : " + evaluation.getMatiere().getNom()
                    + "\nDate : " + quand + " (" + evaluation.getDureeMinutes() + " min)"
                    + (evaluation.getSalle() == null || evaluation.getSalle().isBlank() ? "" : "\nSalle : " + evaluation.getSalle())
                    + (evaluation.getDescription() == null || evaluation.getDescription().isBlank() ? "" : "\n" + evaluation.getDescription());
            String objet = evaluation.getTypeEvaluation().getLabel() + " prévu le "
                    + evaluation.getDateEvaluation().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            for (Eleve e : eleveRepo.findByClasse(c)) {
                messages.envoyer(moi, e.getParent(), objet, corps, false);
                messages.envoyer(moi, e.getCompte(), objet, corps, false);
            }
        }

        ra.addFlashAttribute("ok", "Évaluation enregistrée."
                + (autres > 0 ? " Attention : cette classe a déjà " + autres + " autre(s) évaluation(s) ce jour-là." : ""));
        return "redirect:/evaluations";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        Evaluation ev = repo.findById(id).orElseThrow();
        tenant.verifier(ev.getClasse().getEcole());
        if (!echeances.peutModifier(compte.courant(), ev.getAuteur())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        try {
            repo.deleteById(id);
            journal.log("SUPPRESSION", "Évaluation id=" + id);
            ra.addFlashAttribute("ok", "Évaluation supprimée.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", "Suppression impossible.");
        }
        return "redirect:/evaluations";
    }
}
