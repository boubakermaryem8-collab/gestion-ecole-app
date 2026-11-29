package com.ecole.config;

import com.ecole.model.*;
import com.ecole.repository.*;
import com.ecole.service.EcheanceService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;

/**
 * Données de démonstration : DEUX écoles indépendantes, chacune avec ses 6 profils
 * (administrateur, directeur, enseignant, comptable, parent, élève), des classes, des élèves,
 * des notes, des paiements, des absences, des devoirs et des évaluations.
 * Créées uniquement si la base est vide. Dates relatives à aujourd'hui.
 */
@Component
public class DataLoader implements CommandLineRunner {
    private final EcoleRepository ecoles;
    private final UtilisateurRepository users;
    private final ClasseRepository classes;
    private final MatiereRepository matieres;
    private final EleveRepository eleves;
    private final NoteRepository notes;
    private final PaiementRepository paiements;
    private final AbsenceRepository absences;
    private final DevoirRepository devoirs;
    private final EvaluationRepository evaluations;
    private final PasswordEncoder encoder;
    private final Map<String, String> hashs = new HashMap<>();

    public DataLoader(EcoleRepository ecoles, UtilisateurRepository users, ClasseRepository classes,
                      MatiereRepository matieres, EleveRepository eleves, NoteRepository notes,
                      PaiementRepository paiements, AbsenceRepository absences, DevoirRepository devoirs,
                      EvaluationRepository evaluations, PasswordEncoder encoder) {
        this.ecoles = ecoles; this.users = users; this.classes = classes; this.matieres = matieres;
        this.eleves = eleves; this.notes = notes; this.paiements = paiements; this.absences = absences;
        this.devoirs = devoirs; this.evaluations = evaluations; this.encoder = encoder;
    }

    // Profils des 17 élèves de démonstration (identiques dans chaque école)
    private static final String[] PRENOMS = {"Yassine", "Amira", "Mohamed", "Sarra", "Ahmed", "Lina", "Omar", "Nour",
            "Youssef", "Ines", "Karim", "Maram", "Adam", "Syrine", "Rayen", "Hiba", "Aziz"};
    private static final String[] NOMS = {"Gharbi", "Trabelsi", "Ben Salah", "Jebali", "Mansouri", "Hamdi", "Chaouch",
            "Bouazizi", "Khelifi", "Sassi", "Dridi", "Ayari", "Zouari", "Mejri", "Saidi", "Nasri", "Cherif"};
    private static final double[] BASE = {14, 12, 7, 16, 11, 8.5, 15, 13, 10.5, 13, 17, 12, 6, 14.5, 9, 15.5, 11.5};
    private static final double[] BAISSE_T2 = {0, 0, -2.5, 0, 0, 0, 0, 0, 0, -3.5, 0, 0, 0, 0, 0, 0, 0};
    private static final int[] ABS_TOTAL = {0, 2, 5, 1, 0, 0, 1, 0, 2, 4, 0, 1, 1, 0, 3, 0, 1};
    private static final int[] ABS_NON_JUSTIFIEES = {0, 0, 4, 0, 0, 0, 0, 0, 1, 4, 0, 0, 1, 0, 1, 0, 0};
    private static final double[] PAYE = {1, 1, 0.3, 1, 0.67, 0.33, 1, 1, 0.67, 0.5, 1, 1, 0.33, 1, 0.67, 1, 0.33};
    private static final double[] OFFSET_MATIERE = {1, 0, -1, 0.5};

    @Override
    public void run(String... args) {
        if (ecoles.count() > 0) return;
        if (users.count() > 0) {
            System.err.println("[DataLoader] Ancienne base sans école détectée : supprimez le dossier ./data "
                    + "(ou videz la base) pour recréer les données de démonstration multi-écoles.");
            return;
        }
        seedEcole("École Abou el Kacem Chebbi", "Tunis", "ecole.tn", 0, 0);
        seedEcole("École Ibn Khaldoun", "Sfax", "ibnkhaldoun.tn", 5, -1.0);
    }

    private void seedEcole(String nomEcole, String ville, String domaine, int decalage, double deltaNotes) {
        Ecole ecole = new Ecole();
        ecole.setNom(nomEcole); ecole.setVille(ville);
        ecoles.save(ecole);

        creer(ecole, "Administration " + ville, "admin@" + domaine, "admin123", Role.ADMIN);
        creer(ecole, "Directeur " + ville, "directeur@" + domaine, "directeur123", Role.DIRECTEUR);
        Utilisateur prof = creer(ecole, "M. Ben Ali (" + ville + ")", "prof@" + domaine, "prof123", Role.ENSEIGNANT);
        creer(ecole, "Mme Jlassi (" + ville + ")", "prof2@" + domaine, "prof123", Role.ENSEIGNANT);
        creer(ecole, "Mme Trabelsi (" + ville + ")", "compta@" + domaine, "compta123", Role.COMPTABLE);

        Classe cp = classe(ecole, "CP", "A", 8);
        Classe ce1 = classe(ecole, "CE1", "A", 7);
        Classe ce2 = classe(ecole, "CE2", "A", 20);
        Classe[] parClasse = {cp, cp, cp, cp, cp, cp, cp, ce1, ce1, ce1, ce1, ce1, ce1, ce1, ce2, ce2, ce2};

        String[] nomsMat = {"Mathématiques", "Français", "Arabe", "Éveil scientifique"};
        double[] coefs = {2, 2, 2, 1};
        Matiere[] mats = new Matiere[4];
        for (int i = 0; i < 4; i++) {
            Matiere m = new Matiere();
            m.setEcole(ecole); m.setNom(nomsMat[i]); m.setCoefficient(coefs[i]); m.setNiveau("Tous");
            mats[i] = matieres.save(m);
        }

        for (int i = 0; i < 17; i++) {
            String nom = NOMS[(i + decalage) % 17];
            String prenom = PRENOMS[(i + decalage * 2) % 17];
            // Parent : le premier élève est rattaché au compte de démonstration parent@
            Utilisateur parent = i == 0
                    ? creer(ecole, "Famille " + nom, "parent@" + domaine, "parent123", Role.PARENT)
                    : creer(ecole, "Famille " + nom, "parent" + i + "@" + domaine, "parent123", Role.PARENT);
            Utilisateur compteEleve = i == 0
                    ? creer(ecole, prenom + " " + nom, "eleve@" + domaine, "eleve123", Role.ELEVE) : null;

            Eleve e = new Eleve();
            e.setEcole(ecole); e.setNom(nom); e.setPrenom(prenom); e.setClasse(parClasse[i]);
            e.setParent(parent); e.setCompte(compteEleve);
            e.setScolariteTotale(parClasse[i] == cp ? 1200 : parClasse[i] == ce1 ? 1300 : 1400);
            if (i == 1 || i == 6 || i == 12) e.setAnneeScolaire("2025-2026");
            eleves.save(e);

            for (int t = 1; t <= 2; t++) {
                for (int k = 0; k < 4; k++) {
                    double v = BASE[i] + deltaNotes + OFFSET_MATIERE[k] + (t == 2 ? BAISSE_T2[i] : 0);
                    Note n = new Note();
                    n.setEleve(e); n.setMatiere(mats[k]); n.setTrimestre(t);
                    n.setValeur(Math.round(Math.max(0, Math.min(20, v)) * 4) / 4.0);
                    notes.save(n);
                }
            }
            paiementsDe(e, PAYE[i]);
            absencesDe(e, i);
        }

        devoirsEtEvaluations(prof, cp, ce1, mats);
    }

    private void paiementsDe(Eleve e, double ratio) {
        double[] tranches = ratio >= 1 ? new double[]{0.4, 0.3, 0.3}
                : ratio >= 0.6 ? new double[]{0.4, ratio - 0.4} : new double[]{ratio};
        int[] jours = {75, 45, 15};
        String[] modes = {"ESPECES", "VIREMENT", "MOBILE_MONEY"};
        for (int k = 0; k < tranches.length; k++) {
            Paiement p = new Paiement();
            p.setEleve(e);
            p.setMontant(Math.round(e.getScolariteTotale() * tranches[k]));
            p.setMode(modes[k % 3]);
            p.setLibelle("Tranche " + (k + 1));
            p.setDatePaiement(LocalDateTime.now(ZoneId.of("Africa/Tunis")).minusDays(jours[k]));
            p.setAnneeScolaire(e.getAnneeScolaire());
            paiements.save(p);
        }
    }

    private void absencesDe(Eleve e, int i) {
        for (int k = 0; k < ABS_TOTAL[i]; k++) {
            Absence a = new Absence();
            a.setEleve(e);
            a.setDateAbsence(jour(-(2 + k * 9 + i % 4)));
            boolean nonJustifiee = k < ABS_NON_JUSTIFIEES[i];
            a.setJustifiee(!nonJustifiee);
            a.setMotif(nonJustifiee ? null : "Maladie");
            absences.save(a);
        }
    }

    private void devoirsEtEvaluations(Utilisateur prof, Classe cp, Classe ce1, Matiere[] m) {
        devoir(prof, cp, m[0], "Exercices 1 à 5 page 24", "Faire les exercices 1 à 5 du manuel, page 24.", -4, 2);
        devoir(prof, cp, m[1], "Rédaction : ma journée à l'école", "5 lignes minimum, soigner l'écriture.", -1, 5);
        devoir(prof, cp, m[2], "Copier la leçon 3", "Copier la leçon au propre dans le cahier.", -9, -3);
        devoir(prof, cp, m[3], "Dessiner le cycle de l'eau", "Dessin légendé sur une feuille A4.", 0, 9);
        devoir(prof, ce1, m[0], "Table de multiplication de 7", "Savoir réciter la table de 7.", -2, 4);

        evaluation(prof, cp, m[0], TypeEvaluation.CONTROLE, "Contrôle : additions et soustractions", 3, LocalTime.of(8, 30), 45, "Salle 1", "Additions et soustractions jusqu'à 100.");
        evaluation(prof, cp, m[1], TypeEvaluation.DEVOIR_SURVEILLE, "Devoir surveillé de lecture", 7, LocalTime.of(10, 0), 60, "Salle 1", "Texte et questions de compréhension.");
        evaluation(prof, cp, m[3], TypeEvaluation.ORAL_SYNTHESE, "Oral de synthèse : les 5 sens", 14, LocalTime.of(9, 0), 20, "Salle 2", "Présentation orale individuelle de 3 minutes.");
        evaluation(prof, cp, m[2], TypeEvaluation.EXAMEN, "Examen du 1er trimestre", 21, LocalTime.of(8, 0), 90, "Salle 1", "Toute la matière du trimestre.");
        evaluation(prof, cp, m[1], TypeEvaluation.CONTROLE, "Contrôle de dictée", -5, LocalTime.of(9, 0), 30, "Salle 1", "Dictée préparée.");
        evaluation(prof, ce1, m[1], TypeEvaluation.CONTROLE, "Contrôle de conjugaison", 4, LocalTime.of(9, 30), 40, "Salle 3", "Présent des verbes du 1er groupe.");
    }

    // ---------------------------------------------------------------- outils
    private Utilisateur creer(Ecole ecole, String nom, String email, String mdp, Role role) {
        Utilisateur u = new Utilisateur();
        u.setEcole(ecole); u.setNom(nom); u.setEmail(email); u.setRole(role);
        u.setMotDePasse(hashs.computeIfAbsent(mdp, encoder::encode));   // un seul hachage BCrypt par mot de passe
        return users.save(u);
    }

    private Classe classe(Ecole ecole, String niveau, String section, int capacite) {
        Classe c = new Classe();
        c.setEcole(ecole); c.setNiveau(niveau); c.setSection(section); c.setCapacite(capacite);
        return classes.save(c);
    }

    /** Jour ouvré (on saute le dimanche) à + n jours d'aujourd'hui. */
    private LocalDate jour(int n) {
        LocalDate d = EcheanceService.aujourdhui().plusDays(n);
        return d.getDayOfWeek() == DayOfWeek.SUNDAY ? d.plusDays(1) : d;
    }

    private void devoir(Utilisateur auteur, Classe classe, Matiere m, String titre, String desc, int publieJ, int remiseJ) {
        Devoir d = new Devoir();
        d.setTitre(titre); d.setDescription(desc); d.setClasse(classe); d.setMatiere(m); d.setAuteur(auteur);
        d.setDatePublication(jour(publieJ)); d.setDateRemise(jour(remiseJ));
        devoirs.save(d);
    }

    private void evaluation(Utilisateur auteur, Classe classe, Matiere m, TypeEvaluation type, String titre,
                            int dansJ, LocalTime heure, int duree, String salle, String desc) {
        Evaluation e = new Evaluation();
        e.setTitre(titre); e.setTypeEvaluation(type); e.setClasse(classe); e.setMatiere(m); e.setAuteur(auteur);
        e.setDateEvaluation(jour(dansJ)); e.setHeureDebut(heure); e.setDureeMinutes(duree);
        e.setSalle(salle); e.setDescription(desc);
        evaluations.save(e);
    }
}
