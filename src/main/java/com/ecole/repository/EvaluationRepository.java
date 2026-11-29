package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.*;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
    List<Evaluation> findByClasseIn(List<Classe> classes);
    List<Evaluation> findByClasseAndDateEvaluation(Classe classe, LocalDate dateEvaluation);
}
