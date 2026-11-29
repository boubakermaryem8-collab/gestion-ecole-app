package com.ecole.config;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    public SecurityFilterChain filtres(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(a -> a
                .requestMatchers("/login", "/style.css").permitAll()
                // Administration uniquement
                // Annonces : admin et directeur
                .requestMatchers("/messages/annonce").hasAnyRole("ADMIN", "DIRECTEUR")
                // Tableaux de bord (BI) : le financier est aussi ouvert au comptable
                .requestMatchers("/dashboard/financier").hasAnyRole("ADMIN", "DIRECTEUR", "COMPTABLE")
                .requestMatchers("/dashboard/**").hasAnyRole("ADMIN", "DIRECTEUR")
                // Saisie des absences
                .requestMatchers("/absences/**").hasAnyRole("ADMIN", "ENSEIGNANT")
                .requestMatchers("/classes/**", "/matieres/**", "/utilisateurs/**", "/journal/**").hasRole("ADMIN")
                // Reçus : admin, comptable et parent (contrôle du parent dans le contrôleur)
                .requestMatchers("/paiements/*/recu").hasAnyRole("ADMIN", "COMPTABLE", "PARENT")
                .requestMatchers("/eleves/**", "/paiements/**").hasAnyRole("ADMIN", "COMPTABLE")
                .requestMatchers("/notes/**").hasAnyRole("ADMIN", "ENSEIGNANT")
                .requestMatchers("/mon-espace/**").hasRole("PARENT")
                // Devoirs : tout le monde peut consulter, seuls admin/enseignant modifient
                .requestMatchers(HttpMethod.GET, "/devoirs").authenticated()
                .requestMatchers("/devoirs/**").hasAnyRole("ADMIN", "ENSEIGNANT")
                // Évaluations (contrôles, devoirs surveillés, examens, oraux) : même principe
                .requestMatchers(HttpMethod.GET, "/evaluations").authenticated()
                .requestMatchers("/evaluations/**").hasAnyRole("ADMIN", "ENSEIGNANT")
                // Calendrier scolaire : tout utilisateur connecté (les données sont filtrées par profil)
                .requestMatchers("/calendrier/**").authenticated()
                .anyRequest().authenticated())
            .formLogin(f -> f.loginPage("/login").defaultSuccessUrl("/", true).permitAll())
            .logout(l -> l.logoutSuccessUrl("/login?logout"));
        return http.build();
    }
}
