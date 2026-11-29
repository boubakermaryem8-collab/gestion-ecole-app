package com.ecole.service;

import com.ecole.model.*;
import com.ecole.repository.*;
import org.springframework.stereotype.Service;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Module Business Intelligence & Aide à la décision.
 * Chaque méthode calcule les indicateurs d'UNE école et les renvoie sous forme de map
 * (clé -> valeur) directement utilisable par les pages Thymeleaf et par Chart.js.
 */
@Service
public class DashboardService {
    public record Paire(String libelle, double valeur) {}
    public record ClasseStat(String nom, long effectif, int capacite, long taux, String statut) {}
    public record Retard(String eleve, String classe, String parent, double du, double paye, long taux) {}
    public record Difficulte(String eleve, String classe, double moyenne, String niveau) {}
    public record AbsEleve(String eleve, String classe, long total, long nonJustifiees, Double moyenne, boolean repetitif) {}
    public record Risque(String eleve, String classe, int score, String niveau, String css, List<String> motifs,
                         String action, boolean echec, boolean abandon, boolean impaye) {}

    private static final DateTimeFormatter MOIS = DateTimeFormatter.ofPattern("MM/yyyy");

    private final ClasseRepository classeRepo;
    private final EleveRepository eleveRepo;
    private final UtilisateurRepository userRepo;
    private final NoteRepository noteRepo;
    private final PaiementRepository paiementRepo;
    private final AbsenceRepository absenceRepo;

    public DashboardService(ClasseRepository classeRepo, EleveRepository eleveRepo, UtilisateurRepository userRepo,
                            NoteRepository noteRepo, PaiementRepository paiementRepo, AbsenceRepository absenceRepo) {
        this.classeRepo = classeRepo; this.eleveRepo = eleveRepo; this.userRepo = userRepo;
        this.noteRepo = noteRepo; this.paiementRepo = paiementRepo; this.absenceRepo = absenceRepo;
    }

    // ------------------------------------------------------------------ 1. GÉNÉRAL
    public Map<String, Object> general(Ecole ecole) {
        List<Classe> classes = classeRepo.findByEcole(ecole);
        List<Eleve> eleves = eleveRepo.findByEcole(ecole);
        Map<Long, Long> effectifs = eleves.stream().filter(e -> e.getClasse() != null)
                .collect(Collectors.groupingBy(e -> e.getClasse().getId(), Collectors.counting()));

        List<ClasseStat> stats = new ArrayList<>();
        Map<String, Long> parNiveau = new LinkedHashMap<>();
        long capaciteTotale = 0, effectifClasses = 0;
        for (Classe c : classes) {
            long eff = effectifs.getOrDefault(c.getId(), 0L);
            long taux = c.getCapacite() == 0 ? 0 : Math.round(100.0 * eff / c.getCapacite());
            String statut = taux >= 100 ? "Pleine" : taux >= 90 ? "Presque pleine" : taux < 50 ? "Sous-remplie" : "Normale";
            stats.add(new ClasseStat(EcheanceService.libelleClasse(c), eff, c.getCapacite(), taux, statut));
            parNiveau.merge(c.getNiveau() == null ? "?" : c.getNiveau(), eff, Long::sum);
            capaciteTotale += c.getCapacite();
            effectifClasses += eff;
        }
        Map<String, Long> parAnnee = new TreeMap<>();
        for (Eleve e : eleves) parAnnee.merge(e.getAnneeScolaire() == null ? "N/A" : e.getAnneeScolaire(), 1L, Long::sum);

        List<String> alertes = new ArrayList<>();
        for (ClasseStat s : stats) {
            if (s.statut().equals("Pleine") || s.statut().equals("Presque pleine"))
                alertes.add("Classe " + s.nom() + " : " + s.statut().toLowerCase() + " (" + s.effectif() + "/" + s.capacite() + ").");
            if (s.statut().equals("Sous-remplie"))
                alertes.add("Classe " + s.nom() + " sous-remplie (" + s.effectif() + "/" + s.capacite() + ") : envisager un regroupement.");
        }

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("nbEleves", eleves.size());
        r.put("nbEnseignants", userRepo.findByEcoleAndRole(ecole, Role.ENSEIGNANT).size());
        r.put("nbClasses", classes.size());
        r.put("capaciteTotale", capaciteTotale);
        r.put("tauxOccupation", capaciteTotale == 0 ? 0 : Math.round(100.0 * effectifClasses / capaciteTotale));
        r.put("classeStats", stats);
        r.put("alertes", alertes);
        r.put("labelsClasses", stats.stream().map(ClasseStat::nom).toList());
        r.put("effectifsClasses", stats.stream().map(ClasseStat::effectif).toList());
        r.put("capacitesClasses", stats.stream().map(ClasseStat::capacite).toList());
        r.put("labelsNiveaux", new ArrayList<>(parNiveau.keySet()));
        r.put("valeursNiveaux", new ArrayList<>(parNiveau.values()));
        r.put("labelsAnnees", new ArrayList<>(parAnnee.keySet()));
        r.put("valeursAnnees", new ArrayList<>(parAnnee.values()));
        return r;
    }

    // ------------------------------------------------------------------ 2. FINANCIER
    public Map<String, Object> financier(Ecole ecole) {
        List<Eleve> eleves = eleveRepo.findByEcole(ecole);
        List<Paiement> paiements = paiementRepo.findByEleveEcole(ecole);

        double attendu = eleves.stream().mapToDouble(Eleve::getScolariteTotale).sum();
        double encaisse = paiements.stream().mapToDouble(Paiement::getMontant).sum();
        double reste = attendu - encaisse;

        Map<YearMonth, Double> parMois = new TreeMap<>();
        for (Paiement p : paiements) {
            if (p.getDatePaiement() != null) parMois.merge(YearMonth.from(p.getDatePaiement()), p.getMontant(), Double::sum);
        }
        // Prévision simple : on encaisse chaque mois la moyenne observée, dans la limite du reste à payer
        double moyenneMensuelle = parMois.isEmpty() ? 0 : encaisse / parMois.size();
        double restant = Math.max(0, reste);
        YearMonth debutPrev = YearMonth.from(EcheanceService.aujourdhui()).plusMonths(1);
        List<String> labelsPrev = new ArrayList<>();
        List<Double> valeursPrev = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            double prev = Math.min(moyenneMensuelle, restant);
            restant -= prev;
            labelsPrev.add(debutPrev.plusMonths(i).format(MOIS));
            valeursPrev.add(r2(prev));
        }

        Map<Long, Double> payeParEleve = paiements.stream().collect(
                Collectors.groupingBy(p -> p.getEleve().getId(), Collectors.summingDouble(Paiement::getMontant)));
        List<Retard> retards = new ArrayList<>();
        for (Eleve e : eleves) {
            double paye = payeParEleve.getOrDefault(e.getId(), 0.0);
            double du = e.getScolariteTotale() - paye;
            if (du > 0.009) {
                long taux = e.getScolariteTotale() == 0 ? 0 : Math.round(100.0 * paye / e.getScolariteTotale());
                retards.add(new Retard(nom(e), EcheanceService.libelleClasse(e.getClasse()),
                        e.getParent() == null ? "—" : e.getParent().getNom(), r2(du), r2(paye), taux));
            }
        }
        retards.sort(Comparator.comparingDouble(Retard::du).reversed());

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("attendu", r2(attendu));
        r.put("encaisse", r2(encaisse));
        r.put("reste", r2(reste));
        r.put("tauxRecouvrement", attendu == 0 ? 0 : Math.round(100.0 * encaisse / attendu));
        r.put("labelsMois", parMois.keySet().stream().map(y -> y.format(MOIS)).toList());
        r.put("valeursMois", parMois.values().stream().map(DashboardService::r2).toList());
        r.put("labelsPrev", labelsPrev);
        r.put("valeursPrev", valeursPrev);
        r.put("retards", retards);
        return r;
    }

    // ------------------------------------------------------------------ 3. PÉDAGOGIQUE
    public Map<String, Object> pedagogique(Ecole ecole) {
        List<Eleve> eleves = eleveRepo.findByEcole(ecole);
        Map<Long, Eleve> parId = eleves.stream().collect(Collectors.toMap(Eleve::getId, e -> e));
        List<Note> notes = noteRepo.findByEleveEcole(ecole);
        Map<Long, Double> moyennes = moyennesEleves(notes);

        Map<String, List<Double>> parClasse = new TreeMap<>(), parNiveau = new TreeMap<>();
        for (Map.Entry<Long, Double> en : moyennes.entrySet()) {
            Eleve e = parId.get(en.getKey());
            if (e == null || e.getClasse() == null) continue;
            parClasse.computeIfAbsent(EcheanceService.libelleClasse(e.getClasse()), k -> new ArrayList<>()).add(en.getValue());
            parNiveau.computeIfAbsent(String.valueOf(e.getClasse().getNiveau()), k -> new ArrayList<>()).add(en.getValue());
        }
        Map<String, List<Double>> notesParMatiere = new TreeMap<>();
        for (Note n : notes) {
            notesParMatiere.computeIfAbsent(n.getMatiere().getNom(), k -> new ArrayList<>()).add(n.getValeur());
        }
        List<Paire> classement = notesParMatiere.entrySet().stream()
                .map(en -> new Paire(en.getKey(), r2(moy(en.getValue()))))
                .sorted(Comparator.comparingDouble(Paire::valeur).reversed()).toList();

        List<Difficulte> difficultes = new ArrayList<>();
        for (Map.Entry<Long, Double> en : moyennes.entrySet()) {
            Eleve e = parId.get(en.getKey());
            if (e == null || en.getValue() >= 10) continue;
            difficultes.add(new Difficulte(nom(e), EcheanceService.libelleClasse(e.getClasse()), r2(en.getValue()),
                    en.getValue() < 8 ? "Accompagnement prioritaire" : "À surveiller"));
        }
        difficultes.sort(Comparator.comparingDouble(Difficulte::moyenne));

        List<String> labelsTrim = new ArrayList<>();
        List<Double> valeursTrim = new ArrayList<>();
        for (int t = 1; t <= 3; t++) {
            final int trim = t;
            List<Double> v = notes.stream().filter(n -> n.getTrimestre() == trim).map(Note::getValeur).toList();
            if (!v.isEmpty()) { labelsTrim.add("Trimestre " + t); valeursTrim.add(r2(moy(v))); }
        }

        long reussis = moyennes.values().stream().filter(v -> v >= 10).count();
        long tauxReussite = moyennes.isEmpty() ? 0 : Math.round(100.0 * reussis / moyennes.size());

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("moyenneGenerale", r2(moy(new ArrayList<>(moyennes.values()))));
        r.put("tauxReussite", tauxReussite);
        r.put("tauxEchec", moyennes.isEmpty() ? 0 : 100 - tauxReussite);
        r.put("nbEnDifficulte", difficultes.size());
        r.put("labelsClasses", new ArrayList<>(parClasse.keySet()));
        r.put("valeursClasses", parClasse.values().stream().map(v -> r2(moy(v))).toList());
        r.put("labelsNiveaux", new ArrayList<>(parNiveau.keySet()));
        r.put("valeursNiveaux", parNiveau.values().stream().map(v -> r2(moy(v))).toList());
        r.put("classementMatieres", classement);
        r.put("labelsMatieres", classement.stream().map(Paire::libelle).toList());
        r.put("valeursMatieres", classement.stream().map(Paire::valeur).toList());
        r.put("labelsTrim", labelsTrim);
        r.put("valeursTrim", valeursTrim);
        r.put("difficultes", difficultes);
        return r;
    }

    // ------------------------------------------------------------------ 4. ABSENCES
    public Map<String, Object> absences(Ecole ecole) {
        List<Eleve> eleves = eleveRepo.findByEcole(ecole);
        List<Absence> absences = absenceRepo.findByEleveEcole(ecole);
        Map<Long, Double> moyennes = moyennesEleves(noteRepo.findByEleveEcole(ecole));

        long total = absences.size();
        long justifiees = absences.stream().filter(Absence::isJustifiee).count();
        long jours = joursDeClasse();

        Map<YearMonth, Long> parMois = new TreeMap<>();
        for (Absence a : absences) if (a.getDateAbsence() != null) parMois.merge(YearMonth.from(a.getDateAbsence()), 1L, Long::sum);

        Map<Long, Long> absParEleve = absences.stream().collect(Collectors.groupingBy(a -> a.getEleve().getId(), Collectors.counting()));
        Map<Long, Long> nonJustParEleve = absences.stream().filter(a -> !a.isJustifiee())
                .collect(Collectors.groupingBy(a -> a.getEleve().getId(), Collectors.counting()));

        // Taux d'absentéisme par classe = absences / (effectif x jours de classe écoulés)
        Map<Long, Long> absParClasse = new HashMap<>(), effParClasse = new HashMap<>();
        for (Eleve e : eleves) {
            if (e.getClasse() == null) continue;
            effParClasse.merge(e.getClasse().getId(), 1L, Long::sum);
            absParClasse.merge(e.getClasse().getId(), absParEleve.getOrDefault(e.getId(), 0L), Long::sum);
        }
        List<Paire> tauxClasses = new ArrayList<>();
        for (Classe c : classeRepo.findByEcole(ecole)) {
            long eff = effParClasse.getOrDefault(c.getId(), 0L);
            double taux = (eff == 0 || jours == 0) ? 0 : 100.0 * absParClasse.getOrDefault(c.getId(), 0L) / (eff * jours);
            tauxClasses.add(new Paire(EcheanceService.libelleClasse(c), r2(taux)));
        }

        List<AbsEleve> absEleves = new ArrayList<>();
        for (Eleve e : eleves) {
            long t = absParEleve.getOrDefault(e.getId(), 0L);
            if (t == 0) continue;
            long nj = nonJustParEleve.getOrDefault(e.getId(), 0L);
            Double moy = moyennes.get(e.getId());
            absEleves.add(new AbsEleve(nom(e), EcheanceService.libelleClasse(e.getClasse()), t, nj,
                    moy == null ? null : r2(moy), nj >= 3));
        }
        absEleves.sort(Comparator.comparingLong(AbsEleve::total).reversed());

        // Corrélation absences / moyenne (coefficient de Pearson)
        List<double[]> points = new ArrayList<>();
        for (Eleve e : eleves) {
            Double moy = moyennes.get(e.getId());
            if (moy != null) points.add(new double[]{absParEleve.getOrDefault(e.getId(), 0L), moy});
        }
        Double correlation = pearson(points);
        String interpretation = "Pas assez de données pour mesurer la relation.";
        if (correlation != null) {
            double a = Math.abs(correlation);
            String force = a < 0.3 ? "faible" : a < 0.6 ? "modérée" : "forte";
            interpretation = "Relation " + force + (correlation < 0
                    ? " : les élèves les plus absents ont tendance à avoir des moyennes plus basses."
                    : " : pas de lien négatif observé entre absences et moyennes.");
        }

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("totalAbs", total);
        r.put("justifiees", justifiees);
        r.put("nonJustifiees", total - justifiees);
        r.put("joursClasse", jours);
        r.put("labelsMois", parMois.keySet().stream().map(y -> y.format(MOIS)).toList());
        r.put("valeursMois", new ArrayList<>(parMois.values()));
        r.put("tauxClasses", tauxClasses);
        r.put("labelsClasses", tauxClasses.stream().map(Paire::libelle).toList());
        r.put("valeursClasses", tauxClasses.stream().map(Paire::valeur).toList());
        r.put("absEleves", absEleves);
        r.put("correlation", correlation == null ? null : r2(correlation));
        r.put("interpretation", interpretation);
        return r;
    }

    // ------------------------------------------------------------------ 9. EARLY WARNING SYSTEM
    public Map<String, Object> risques(Ecole ecole) {
        List<Eleve> eleves = eleveRepo.findByEcole(ecole);
        List<Note> notes = noteRepo.findByEleveEcole(ecole);
        Map<Long, Double> moyennes = moyennesEleves(notes);
        Map<Integer, Map<Long, Double>> parTrim = new HashMap<>();
        for (int t = 1; t <= 3; t++) {
            final int trim = t;
            parTrim.put(t, moyennesEleves(notes.stream().filter(n -> n.getTrimestre() == trim).toList()));
        }
        Map<Long, Long> nonJust = absenceRepo.findByEleveEcole(ecole).stream().filter(a -> !a.isJustifiee())
                .collect(Collectors.groupingBy(a -> a.getEleve().getId(), Collectors.counting()));
        Map<Long, Double> paye = paiementRepo.findByEleveEcole(ecole).stream().collect(
                Collectors.groupingBy(p -> p.getEleve().getId(), Collectors.summingDouble(Paiement::getMontant)));

        List<Risque> risques = new ArrayList<>();
        for (Eleve e : eleves) {
            int score = 0;
            List<String> motifs = new ArrayList<>();
            boolean echec = false, impaye = false;

            Double moy = moyennes.get(e.getId());
            if (moy != null && moy < 10) {
                echec = true;
                score += moy < 8 ? 3 : 2;
                motifs.add((moy < 8 ? "Moyenne très faible : " : "Risque d'échec, moyenne : ") + r2(moy) + "/20");
            }
            // Baisse : comparaison des deux derniers trimestres disponibles
            List<Double> serie = new ArrayList<>();
            for (int t = 1; t <= 3; t++) {
                Double v = parTrim.get(t).get(e.getId());
                if (v != null) serie.add(v);
            }
            boolean baisse = serie.size() >= 2 && serie.get(serie.size() - 1) - serie.get(serie.size() - 2) <= -2;
            if (baisse) {
                score += 2;
                motifs.add("Baisse des résultats (" + r2(serie.get(serie.size() - 1) - serie.get(serie.size() - 2)) + " point(s) entre deux trimestres)");
            }
            long nj = nonJust.getOrDefault(e.getId(), 0L);
            boolean absRepetees = nj >= 3;
            if (absRepetees) {
                score += 2;
                motifs.add("Absences répétées non justifiées (" + nj + ")");
            }
            boolean abandon = absRepetees && baisse;
            if (abandon) {
                score += 1;
                motifs.add("Absences répétées ET baisse des résultats : risque d'abandon scolaire");
            }
            double du = e.getScolariteTotale() - paye.getOrDefault(e.getId(), 0.0);
            if (du > 0.009 && e.getScolariteTotale() > 0) {
                double taux = 100.0 * paye.getOrDefault(e.getId(), 0.0) / e.getScolariteTotale();
                if (taux < 30) { impaye = true; score += 2; motifs.add("Risque d'impayés élevé (reste " + r2(du) + " DT, " + Math.round(taux) + " % payé)"); }
                else if (taux < 60) { impaye = true; score += 1; motifs.add("Paiement incomplet (reste " + r2(du) + " DT)"); }
            }
            if (score == 0) continue;

            String niveau = score >= 5 ? "ÉLEVÉ" : score >= 3 ? "MOYEN" : "FAIBLE";
            String css = score >= 5 ? "risque-eleve" : score >= 3 ? "risque-moyen" : "risque-faible";
            String action = score >= 5 ? "Convoquer les parents et mettre en place un soutien rapidement."
                    : score >= 3 ? "Suivi renforcé par l'enseignant et contact avec la famille."
                    : "Surveiller l'évolution.";
            risques.add(new Risque(nom(e), EcheanceService.libelleClasse(e.getClasse()), score, niveau, css,
                    motifs, action, echec, abandon, impaye));
        }
        risques.sort(Comparator.comparingInt(Risque::score).reversed());

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("risques", risques);
        r.put("nbEleve", risques.stream().filter(x -> x.score() >= 5).count());
        r.put("nbMoyen", risques.stream().filter(x -> x.score() >= 3 && x.score() < 5).count());
        r.put("nbFaible", risques.stream().filter(x -> x.score() < 3).count());
        r.put("nbEchec", risques.stream().filter(Risque::echec).count());
        r.put("nbAbandon", risques.stream().filter(Risque::abandon).count());
        r.put("nbImpaye", risques.stream().filter(Risque::impaye).count());
        return r;
    }

    // ------------------------------------------------------------------ outils
    /** Moyenne générale pondérée par les coefficients (même règle que le bulletin). */
    private Map<Long, Double> moyennesEleves(List<Note> notes) {
        Map<Long, Map<Long, List<Note>>> parEleve = new HashMap<>();
        for (Note n : notes) {
            parEleve.computeIfAbsent(n.getEleve().getId(), k -> new HashMap<>())
                    .computeIfAbsent(n.getMatiere().getId(), k -> new ArrayList<>()).add(n);
        }
        Map<Long, Double> res = new HashMap<>();
        for (Map.Entry<Long, Map<Long, List<Note>>> en : parEleve.entrySet()) {
            double somme = 0, coefs = 0;
            for (List<Note> l : en.getValue().values()) {
                double moyMat = l.stream().mapToDouble(Note::getValeur).average().orElse(0);
                double coef = l.get(0).getMatiere().getCoefficient();
                somme += moyMat * coef;
                coefs += coef;
            }
            res.put(en.getKey(), coefs == 0 ? 0 : somme / coefs);
        }
        return res;
    }

    /** Nombre de jours de classe écoulés depuis la rentrée (15 septembre), dimanches exclus. */
    private long joursDeClasse() {
        LocalDate auj = EcheanceService.aujourdhui();
        int annee = auj.getMonthValue() >= 9 ? auj.getYear() : auj.getYear() - 1;
        return LocalDate.of(annee, 9, 15).datesUntil(auj.plusDays(1))
                .filter(d -> d.getDayOfWeek() != DayOfWeek.SUNDAY).count();
    }

    private static Double pearson(List<double[]> pts) {
        int n = pts.size();
        if (n < 3) return null;
        double mx = pts.stream().mapToDouble(p -> p[0]).average().orElse(0);
        double my = pts.stream().mapToDouble(p -> p[1]).average().orElse(0);
        double sxy = 0, sxx = 0, syy = 0;
        for (double[] p : pts) {
            sxy += (p[0] - mx) * (p[1] - my);
            sxx += (p[0] - mx) * (p[0] - mx);
            syy += (p[1] - my) * (p[1] - my);
        }
        if (sxx == 0 || syy == 0) return null;
        return sxy / Math.sqrt(sxx * syy);
    }

    private static double moy(List<Double> v) { return v.stream().mapToDouble(Double::doubleValue).average().orElse(0); }
    private static double r2(double v) { return Math.round(v * 100) / 100.0; }
    private static String nom(Eleve e) { return e.getPrenom() + " " + e.getNom(); }
}
