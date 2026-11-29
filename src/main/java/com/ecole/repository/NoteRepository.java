package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface NoteRepository extends JpaRepository<Note, Long> {
    List<Note> findByEleve(Eleve eleve);
    List<Note> findByEleveEcole(Ecole ecole);
}
