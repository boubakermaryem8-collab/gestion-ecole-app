package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {
    List<Paiement> findByEleve(Eleve eleve);
    List<Paiement> findByEleveEcole(Ecole ecole);
}
