package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface DevoirRepository extends JpaRepository<Devoir, Long> {
    List<Devoir> findByClasse(Classe classe);
    List<Devoir> findByClasseIn(List<Classe> classes);
}
