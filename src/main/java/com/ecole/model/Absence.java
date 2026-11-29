package com.ecole.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

@Entity @Getter @Setter
public class Absence {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne private Eleve eleve;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateAbsence;
    private boolean justifiee;
    private String motif;
}
