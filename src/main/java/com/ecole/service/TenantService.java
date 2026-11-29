package com.ecole.service;

import com.ecole.model.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Multi-école : donne l'école de l'utilisateur connecté et empêche d'accéder
 * aux données d'une autre école (même en devinant un identifiant dans l'URL).
 */
@Service("tenant")
public class TenantService {
    private final CompteService compte;

    public TenantService(CompteService compte) { this.compte = compte; }

    public Utilisateur moi() { return compte.courant(); }

    public Ecole ecole() {
        Ecole e = compte.courant().getEcole();
        if (e == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Compte non rattaché à une école");
        return e;
    }

    /** Nom de l'école affiché dans le menu (utilisable dans Thymeleaf : ${@tenant.nomEcole()}). */
    public String nomEcole() {
        try {
            Authentication a = SecurityContextHolder.getContext().getAuthentication();
            if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) return "Gestion scolaire";
            Ecole e = compte.courant().getEcole();
            return e == null ? "Gestion scolaire" : e.getNom();
        } catch (RuntimeException ex) {
            return "Gestion scolaire";
        }
    }

    /** Lève une erreur 403 si l'école donnée n'est pas celle de l'utilisateur connecté. */
    public void verifier(Ecole autre) {
        if (autre == null || !autre.getId().equals(ecole().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé : autre école");
        }
    }
}
