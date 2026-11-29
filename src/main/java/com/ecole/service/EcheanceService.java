package com.ecole.service;

import com.ecole.model.*;
import com.ecole.repository.*;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;

/**
 * Regroupe devoirs et évaluations en "événements" pour le calendrier scolaire,
 * en respectant ce que chaque profil a le droit de voir :
 * élève = sa classe, parent = les classes de ses enfants, personnel = toutes les classes.
 */
@Service
public class EcheanceService {

    /** Un événement du calendrier. cle = DEVOIR ou nom de TypeEvaluation (sert pour la couleur). */
    public record Evenement(LocalDate date, LocalTime heure, Integer dureeMinutes, String cle, String libelle,
                            String titre, String matiere, String classe, String detail, String lien) {}

    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");

    private final DevoirRepository devoirRepo;
    private final EvaluationRepository evaluationRepo;
    private final EleveRepository eleveRepo;
    private final ClasseRepository classeRepo;

    public EcheanceService(DevoirRepository devoirRepo, EvaluationRepository evaluationRepo,
                           EleveRepository eleveRepo, ClasseRepository classeRepo) {
        this.devoirRepo = devoirRepo; this.evaluationRepo = evaluationRepo;
        this.eleveRepo = eleveRepo; this.classeRepo = classeRepo;
    }

    /** Date du jour à l'heure de Tunis (le serveur cloud est souvent en UTC). */
    public static LocalDate aujourdhui() { return LocalDate.now(TUNIS); }

    public static String libelleClasse(Classe c) {
        return c == null ? "" : (c.getNiveau() + " " + c.getSection()).trim();
    }

    /** Classes dont l'utilisateur a le droit de voir les échéances. */
    public List<Classe> classesVisibles(Utilisateur u) {
        if (u.getRole() == Role.ELEVE) {
            Optional<Eleve> e = eleveRepo.findByCompte(u);
            if (e.isPresent() && e.get().getClasse() != null) return List.of(e.get().getClasse());
            return List.of();
        }
        if (u.getRole() == Role.PARENT) {
            return eleveRepo.findByParent(u).stream().map(Eleve::getClasse)
                    .filter(Objects::nonNull).distinct().toList();
        }
        return classeRepo.findByEcole(u.getEcole());
    }

    /** Seul l'admin ou l'auteur peut modifier/supprimer (les anciens éléments sans auteur restent modifiables). */
    public boolean peutModifier(Utilisateur u, Utilisateur auteur) {
        return u.getRole() == Role.ADMIN || auteur == null || auteur.getId().equals(u.getId());
    }

    /** Tous les événements des classes données, triés par date puis heure. */
    public List<Evenement> evenements(List<Classe> classes) {
        List<Evenement> res = new ArrayList<>();
        if (classes.isEmpty()) return res;

        for (Devoir d : devoirRepo.findByClasseIn(classes)) {
            if (d.getDateRemise() == null) continue;
            res.add(new Evenement(d.getDateRemise(), null, null, "DEVOIR", "Devoir à rendre",
                    d.getTitre(), d.getMatiere() == null ? "" : d.getMatiere().getNom(),
                    libelleClasse(d.getClasse()),
                    d.getDescription() == null ? "" : d.getDescription(), "/devoirs"));
        }
        for (Evaluation e : evaluationRepo.findByClasseIn(classes)) {
            if (e.getDateEvaluation() == null) continue;
            StringBuilder detail = new StringBuilder();
            if (e.getHeureDebut() != null) detail.append(e.getHeureDebut()).append(" · ");
            detail.append(e.getDureeMinutes()).append(" min");
            if (e.getSalle() != null && !e.getSalle().isBlank()) detail.append(" · ").append(e.getSalle());
            if (e.getDescription() != null && !e.getDescription().isBlank()) detail.append("\n").append(e.getDescription());
            res.add(new Evenement(e.getDateEvaluation(), e.getHeureDebut(), e.getDureeMinutes(),
                    e.getTypeEvaluation().name(), e.getTypeEvaluation().getLabel(), e.getTitre(),
                    e.getMatiere() == null ? "" : e.getMatiere().getNom(),
                    libelleClasse(e.getClasse()), detail.toString(), "/evaluations"));
        }
        res.sort(Comparator.comparing(Evenement::date)
                .thenComparing(Evenement::heure, Comparator.nullsFirst(Comparator.<LocalTime>naturalOrder())));
        return res;
    }

    /** Les n prochaines échéances (à partir d'aujourd'hui) visibles par l'utilisateur. */
    public List<Evenement> prochaines(Utilisateur u, int n) {
        LocalDate auj = aujourdhui();
        return evenements(classesVisibles(u)).stream()
                .filter(e -> !e.date().isBefore(auj)).limit(n).toList();
    }
}
