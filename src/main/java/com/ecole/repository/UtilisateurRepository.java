package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    Optional<Utilisateur> findByEmail(String email);
    List<Utilisateur> findByRole(Role role);
    List<Utilisateur> findByRoleIn(List<Role> roles);
    List<Utilisateur> findByEcole(Ecole ecole);
    List<Utilisateur> findByEcoleAndRole(Ecole ecole, Role role);
    List<Utilisateur> findByEcoleAndRoleIn(Ecole ecole, List<Role> roles);
}
