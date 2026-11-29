package com.ecole.service;

import com.ecole.model.Utilisateur;
import com.ecole.repository.UtilisateurRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

/** Connexion des utilisateurs + accès à l'utilisateur connecté. */
@Service
public class CompteService implements UserDetailsService {
    private final UtilisateurRepository repo;

    public CompteService(UtilisateurRepository repo) { this.repo = repo; }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Utilisateur u = repo.findByEmail(email).orElseThrow(() -> new UsernameNotFoundException(email));
        return User.withUsername(u.getEmail()).password(u.getMotDePasse()).roles(u.getRole().name()).build();
    }

    public Utilisateur courant() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return repo.findByEmail(email).orElseThrow();
    }
}
