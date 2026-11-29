package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface EcoleRepository extends JpaRepository<Ecole, Long> {
    Optional<Ecole> findByNom(String nom);
}
