package com.ecole.controller;

import com.ecole.model.*;
import com.ecole.repository.*;
import com.ecole.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Controller
@RequestMapping("/mon-espace")
public class EspaceParentController {
    public record Enfant(Eleve eleve, double moyenne, double solde, List<Paiement> paiements) {}

    private final EleveRepository eleveRepo;
    private final PaiementRepository paiementRepo;
    private final CalculService calcul;
    private final CompteService compte;
    private final EcheanceService echeances;

    public EspaceParentController(EleveRepository eleveRepo, PaiementRepository paiementRepo,
                                  CalculService calcul, CompteService compte, EcheanceService echeances) {
        this.eleveRepo = eleveRepo; this.paiementRepo = paiementRepo; this.calcul = calcul; this.compte = compte;
        this.echeances = echeances;
    }

    @GetMapping
    public String espace(Model m) {
        List<Enfant> enfants = new ArrayList<>();
        for (Eleve e : eleveRepo.findByParent(compte.courant())) {
            double moy = calcul.moyenneGenerale(calcul.bulletin(e));
            enfants.add(new Enfant(e, moy, calcul.solde(e), paiementRepo.findByEleve(e)));
        }
        m.addAttribute("enfants", enfants);
        m.addAttribute("echeances", echeances.prochaines(compte.courant(), 8));
        return "espace-parent";
    }

    @GetMapping("/bulletin/{id}")
    public String bulletin(@PathVariable Long id, Model m) {
        Eleve e = eleveRepo.findById(id).orElseThrow();
        if (e.getParent() == null || !e.getParent().getId().equals(compte.courant().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        var lignes = calcul.bulletin(e);
        m.addAttribute("eleve", e);
        m.addAttribute("lignes", lignes);
        m.addAttribute("generale", calcul.moyenneGenerale(lignes));
        return "bulletin";
    }
}
