# Gestion d'école primaire (mono-école) — Spring Boot

## Lancer en local
Prérequis : Java 17 + Maven.

    mvn spring-boot:run

Puis ouvrir http://localhost:8080  (base H2 créée dans ./data, aucune installation).

## Comptes de démonstration (à changer en production !)
| Rôle        | E-mail            | Mot de passe |
|-------------|-------------------|--------------|
| Admin       | admin@ecole.tn    | admin123     |
| Enseignant  | prof@ecole.tn     | prof123      |
| Comptable   | compta@ecole.tn   | compta123    |
| Parent      | parent@ecole.tn   | parent123    |
| Élève       | eleve@ecole.tn    | eleve123     |

## Multi-école, rôles et comptes de démonstration
Deux écoles indépendantes sont créées au premier démarrage (base vide). Chaque utilisateur est rattaché à UNE école et ne voit que ses données.

| Profil | École 1 (Tunis) | École 2 (Sfax) | Mot de passe |
|--------|-----------------|----------------|--------------|
| Administrateur | admin@ecole.tn | admin@ibnkhaldoun.tn | admin123 |
| Directeur | directeur@ecole.tn | directeur@ibnkhaldoun.tn | directeur123 |
| Enseignant | prof@ecole.tn | prof@ibnkhaldoun.tn | prof123 |
| Comptable | compta@ecole.tn | compta@ibnkhaldoun.tn | compta123 |
| Parent | parent@ecole.tn | parent@ibnkhaldoun.tn | parent123 |
| Élève | eleve@ecole.tn | eleve@ibnkhaldoun.tn | eleve123 |

> Si vous aviez une ancienne base (dossier `./data`), supprimez-la pour recréer ces données.

## Business Intelligence (directeur / administrateur)
`/dashboard` (général), `/dashboard/financier` (aussi pour le comptable), `/dashboard/pedagogique`, `/dashboard/absences`, `/dashboard/risques` (Early Warning System). Graphiques Chart.js (chargé depuis un CDN : connexion internet requise).
Les absences se saisissent dans le menu « Absences » (admin / enseignant).

## Devoirs, contrôles et calendrier scolaire
| Page | URL | Qui peut quoi |
|------|-----|---------------|
| Devoirs à faire | `/devoirs` | Admin/enseignant : publier, modifier, supprimer (son propre devoir ; l'admin peut tout). Élève/parent : consulter consignes et dates limites de leur classe. |
| Contrôles & examens | `/evaluations` | Types : contrôle, devoir surveillé, examen, oral de synthèse (date, heure, durée, salle, programme). Même droits que les devoirs. |
| Calendrier | `/calendrier` | Tous les profils. Vues **mois**, **semaine** (type emploi du temps) et **agenda**, filtre par classe, export `.ics` (Google Agenda, Outlook). |

- Élèves et parents reçoivent un message à chaque nouveau devoir / nouvelle évaluation.
- Un avertissement s'affiche si une classe a déjà une évaluation le même jour.
- Chaque profil ne voit que ses classes : élève = sa classe, parent = classes de ses enfants, personnel = toutes.
- Un bloc « Prochaines échéances » est affiché sur l'accueil et sur l'espace parent.
- Au premier démarrage, des devoirs/évaluations de démonstration (dates relatives à aujourd'hui) et le compte élève sont créés automatiquement.

## Mise en ligne (Render + PostgreSQL, avec le Dockerfile fourni)
1. Pousser le projet sur GitHub (le `Dockerfile` est à la racine).
2. Render : New > PostgreSQL (plan Free) ; noter Hostname, Port, Database, Username, Password (valeurs « Internal »).
3. Render : New > Web Service > dépôt GitHub > Runtime **Docker** (plan Free).
4. Variables d'environnement : `PGHOST`, `PGPORT` (5432), `PGDATABASE`, `PGUSER`, `PGPASSWORD` (le profil `prod` est déjà activé par le Dockerfile).
5. Déployer, ouvrir l'URL `https://xxxx.onrender.com`, se connecter avec un compte de démonstration.
