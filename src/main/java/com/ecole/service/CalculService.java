package com.ecole.service;

import com.ecole.model.*;
import com.ecole.repository.*;
import org.springframework.stereotype.Service;
import java.util.*;

/** Moyennes (avec coefficients) et soldes. */
@Service
public class CalculService {
    public record Ligne(String matiere, double coef, double moyenne) {}

    private final NoteRepository noteRepo;
    private final PaiementRepository paiementRepo;

    public CalculService(NoteRepository noteRepo, PaiementRepository paiementRepo) {
        this.noteRepo = noteRepo;
        this.paiementRepo = paiementRepo;
    }

    /** Une ligne par matière : moyenne des notes de la matière. */
    public List<Ligne> bulletin(Eleve e) {
        Map<Long, List<Note>> parMatiere = new LinkedHashMap<>();
        for (Note n : noteRepo.findByEleve(e)) {
            parMatiere.computeIfAbsent(n.getMatiere().getId(), k -> new ArrayList<>()).add(n);
        }
        List<Ligne> lignes = new ArrayList<>();
        for (List<Note> notes : parMatiere.values()) {
            Matiere m = notes.get(0).getMatiere();
            double moy = notes.stream().mapToDouble(Note::getValeur).average().orElse(0);
            lignes.add(new Ligne(m.getNom(), m.getCoefficient(), arrondi(moy)));
        }
        return lignes;
    }

    /** Moyenne générale = somme(moyenne x coef) / somme(coef). */
    public double moyenneGenerale(List<Ligne> lignes) {
        double somme = 0, coefs = 0;
        for (Ligne l : lignes) {
            somme += l.moyenne() * l.coef();
            coefs += l.coef();
        }
        return coefs == 0 ? 0 : arrondi(somme / coefs);
    }

    public double solde(Eleve e) {
        double paye = paiementRepo.findByEleve(e).stream().mapToDouble(Paiement::getMontant).sum();
        return e.getScolariteTotale() - paye;
    }

    private double arrondi(double v) { return Math.round(v * 100) / 100.0; }
}
