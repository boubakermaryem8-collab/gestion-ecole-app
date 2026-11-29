package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface JournalRepository extends JpaRepository<Journal, Long> {
    List<Journal> findTop100ByEcoleOrderByDateActionDesc(Ecole ecole);
}
