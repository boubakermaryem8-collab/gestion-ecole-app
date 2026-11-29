package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface AbsenceRepository extends JpaRepository<Absence, Long> {
    List<Absence> findByEleveEcole(Ecole ecole);
    List<Absence> findTop100ByEleveEcoleOrderByDateAbsenceDesc(Ecole ecole);
}
