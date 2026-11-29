package com.ecole.controller;

import com.ecole.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/** Tableaux de bord décisionnels (BI) pour le directeur et l'administration. */
@Controller
@RequestMapping("/dashboard")
public class DashboardController {
    private final DashboardService service;
    private final TenantService tenant;

    public DashboardController(DashboardService service, TenantService tenant) {
        this.service = service; this.tenant = tenant;
    }

    @GetMapping
    public String general(Model m) {
        m.addAllAttributes(service.general(tenant.ecole()));
        m.addAttribute("onglet", "general");
        return "dashboard-general";
    }

    @GetMapping("/financier")
    public String financier(Model m) {
        m.addAllAttributes(service.financier(tenant.ecole()));
        m.addAttribute("onglet", "financier");
        return "dashboard-financier";
    }

    @GetMapping("/pedagogique")
    public String pedagogique(Model m) {
        m.addAllAttributes(service.pedagogique(tenant.ecole()));
        m.addAttribute("onglet", "pedagogique");
        return "dashboard-pedagogique";
    }

    @GetMapping("/absences")
    public String absences(Model m) {
        m.addAllAttributes(service.absences(tenant.ecole()));
        m.addAttribute("onglet", "absences");
        return "dashboard-absences";
    }

    @GetMapping("/risques")
    public String risques(Model m) {
        m.addAllAttributes(service.risques(tenant.ecole()));
        m.addAttribute("onglet", "risques");
        return "dashboard-risques";
    }
}
