package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface EleveRepository extends JpaRepository<Eleve, Long> {
    List<Eleve> findByParent(Utilisateur parent);
    List<Eleve> findByClasse(Classe classe);
    Optional<Eleve> findByCompte(Utilisateur compte);
    long countByClasse(Classe classe);
    List<Eleve> findByEcole(Ecole ecole);
    long countByEcole(Ecole ecole);
}
