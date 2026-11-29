package com.ecole.repository;

import com.ecole.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByDestinataireAndMasqueDestinataireFalseOrderByDateEnvoiDesc(Utilisateur u);
    List<Message> findByExpediteurOrderByDateEnvoiDesc(Utilisateur u);
}
