package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface ClasseRepository extends JpaRepository<Classe, Long> {
    List<Classe> findByEcole(Ecole ecole);
    long countByEcole(Ecole ecole);
}
