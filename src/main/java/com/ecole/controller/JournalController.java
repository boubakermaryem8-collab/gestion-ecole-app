package com.ecole.controller;

import com.ecole.repository.JournalRepository;
import com.ecole.service.TenantService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class JournalController {
    private final JournalRepository repo;
    private final TenantService tenant;

    public JournalController(JournalRepository repo, TenantService tenant) { this.repo = repo; this.tenant = tenant; }

    @GetMapping("/journal")
    public String journal(Model m) {
        m.addAttribute("entrees", repo.findTop100ByEcoleOrderByDateActionDesc(tenant.ecole()));
        return "journal";
    }
}
