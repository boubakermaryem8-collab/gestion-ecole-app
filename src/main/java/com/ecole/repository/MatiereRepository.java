package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface MatiereRepository extends JpaRepository<Matiere, Long> {
    List<Matiere> findByEcole(Ecole ecole);
}
