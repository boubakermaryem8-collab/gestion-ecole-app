package com.ecole.controller;

import com.ecole.model.*;
import com.ecole.service.*;
import com.ecole.service.EcheanceService.Evenement;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

/** Calendrier scolaire : devoirs, contrôles, devoirs surveillés, examens, oraux — vues mois / semaine / agenda. */
@Controller
@RequestMapping("/calendrier")
public class CalendrierController {
    /** Une case du calendrier. css = classes CSS (aujourd'hui, hors du mois affiché). */
    public record Jour(LocalDate date, String css, List<Evenement> evenements) {}

    private final EcheanceService echeances;
    private final CompteService compte;

    public CalendrierController(EcheanceService echeances, CompteService compte) {
        this.echeances = echeances; this.compte = compte;
    }

    /** Classes à afficher : le filtre ne peut jamais élargir les droits de l'utilisateur. */
    private List<Classe> classesAffichees(Long classeId) {
        List<Classe> visibles = echeances.classesVisibles(compte.courant());
        if (classeId == null) return visibles;
        return visibles.stream().filter(c -> c.getId().equals(classeId)).toList();
    }

    @GetMapping
    public String calendrier(@RequestParam(defaultValue = "mois") String vue,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                             @RequestParam(required = false) Long classeId, Model m) {
        String v = List.of("mois", "semaine", "agenda").contains(vue) ? vue : "mois";
        LocalDate auj = EcheanceService.aujourdhui();
        LocalDate ref = date != null ? date : auj;
        List<Evenement> evs = echeances.evenements(classesAffichees(classeId));

        LocalDate debut, fin, precedent, suivant;
        String titre;
        if (v.equals("semaine")) {
            debut = ref.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            fin = debut.plusDays(6);
            precedent = ref.minusWeeks(1);
            suivant = ref.plusWeeks(1);
            DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            titre = "Semaine du " + debut.format(f) + " au " + fin.format(f);
        } else {
            LocalDate premier = ref.withDayOfMonth(1);
            debut = premier.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            fin = premier.with(TemporalAdjusters.lastDayOfMonth()).with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
            precedent = premier.minusMonths(1);
            suivant = premier.plusMonths(1);
            String mois = ref.getMonth().getDisplayName(TextStyle.FULL, Locale.FRENCH);
            titre = mois.substring(0, 1).toUpperCase() + mois.substring(1) + " " + ref.getYear();
        }

        // Grille : une liste de semaines, chacune de 7 jours (lundi → dimanche)
        Map<LocalDate, List<Evenement>> parJour = evs.stream().collect(Collectors.groupingBy(Evenement::date));
        List<List<Jour>> semaines = new ArrayList<>();
        List<Jour> courante = new ArrayList<>();
        for (LocalDate d = debut; !d.isAfter(fin); d = d.plusDays(1)) {
            StringBuilder css = new StringBuilder();
            if (d.equals(auj)) css.append("aujourdhui ");
            if (v.equals("mois") && d.getMonthValue() != ref.getMonthValue()) css.append("hors-mois");
            courante.add(new Jour(d, css.toString().trim(), parJour.getOrDefault(d, List.of())));
            if (courante.size() == 7) { semaines.add(courante); courante = new ArrayList<>(); }
        }

        m.addAttribute("vue", v);
        m.addAttribute("titre", titre);
        m.addAttribute("semaines", semaines);
        m.addAttribute("agenda", evs.stream().filter(e -> !e.date().isBefore(ref)).toList());
        m.addAttribute("ref", ref);
        m.addAttribute("precedent", precedent);
        m.addAttribute("suivant", suivant);
        m.addAttribute("classeId", classeId);
        m.addAttribute("classes", echeances.classesVisibles(compte.courant()));
        m.addAttribute("types", TypeEvaluation.values());
        return "calendrier";
    }

    /** Export iCalendar (.ics) : importable dans Google Agenda, Outlook, Apple Calendrier... */
    @GetMapping("/export.ics")
    public ResponseEntity<byte[]> exporter(@RequestParam(required = false) Long classeId) {
        List<Evenement> evs = echeances.evenements(classesAffichees(classeId));
        DateTimeFormatter jour = DateTimeFormatter.BASIC_ISO_DATE;
        DateTimeFormatter heure = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
        String stamp = LocalDateTime.now(ZoneOffset.UTC).format(heure) + "Z";

        StringBuilder sb = new StringBuilder();
        sb.append("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//Gestion Ecole//Calendrier scolaire//FR\r\n")
          .append("CALSCALE:GREGORIAN\r\nX-WR-CALNAME:Calendrier scolaire\r\n");
        for (Evenement e : evs) {
            sb.append("BEGIN:VEVENT\r\n");
            sb.append("UID:").append(Math.abs((e.cle() + e.titre() + e.classe()).hashCode()))
              .append('-').append(e.date().format(jour)).append("@gestion-ecole\r\n");
            sb.append("DTSTAMP:").append(stamp).append("\r\n");
            if (e.heure() != null) {
                LocalDateTime d1 = LocalDateTime.of(e.date(), e.heure());
                int duree = e.dureeMinutes() == null ? 60 : e.dureeMinutes();
                sb.append("DTSTART:").append(d1.format(heure)).append("\r\n");
                sb.append("DTEND:").append(d1.plusMinutes(duree).format(heure)).append("\r\n");
            } else {
                sb.append("DTSTART;VALUE=DATE:").append(e.date().format(jour)).append("\r\n");
                sb.append("DTEND;VALUE=DATE:").append(e.date().plusDays(1).format(jour)).append("\r\n");
            }
            sb.append("SUMMARY:").append(echap(e.libelle() + " : " + e.matiere() + " - " + e.titre())).append("\r\n");
            sb.append("DESCRIPTION:").append(echap("Classe " + e.classe() + (e.detail().isBlank() ? "" : "\n" + e.detail()))).append("\r\n");
            sb.append("END:VEVENT\r\n");
        }
        sb.append("END:VCALENDAR\r\n");

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "text/calendar; charset=UTF-8")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"calendrier-scolaire.ics\"")
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String echap(String s) {
        return s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,")
                .replace("\r", "").replace("\n", "\\n");
    }
}
