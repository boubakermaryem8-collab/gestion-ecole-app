package com.ecole.controller;

import com.ecole.model.Role;
import com.ecole.repository.*;
import com.ecole.service.CompteService;
import com.ecole.service.EcheanceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
    private final CompteService compte;
    private final EleveRepository eleves;
    private final ClasseRepository classes;
    private final EcheanceService echeances;

    public HomeController(CompteService compte, EleveRepository eleves, ClasseRepository classes,
                          EcheanceService echeances) {
        this.compte = compte; this.eleves = eleves; this.classes = classes; this.echeances = echeances;
    }

    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/")
    public String accueil(Model m) {
        var u = compte.courant();
        if (u.getRole() == Role.PARENT) return "redirect:/mon-espace";
        if (u.getRole() == Role.DIRECTEUR) return "redirect:/dashboard";
        m.addAttribute("utilisateur", u);
        m.addAttribute("nbEleves", eleves.countByEcole(u.getEcole()));
        m.addAttribute("nbClasses", classes.countByEcole(u.getEcole()));
        m.addAttribute("echeances", echeances.prochaines(u, 8));
        return "accueil";
    }
}
