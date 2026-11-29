package com.ecole.model;

/** Types d'évaluations affichés dans le calendrier scolaire. */
public enum TypeEvaluation {
    CONTROLE("Contrôle"),
    DEVOIR_SURVEILLE("Devoir surveillé"),
    EXAMEN("Examen"),
    ORAL_SYNTHESE("Oral de synthèse");

    private final String label;

    TypeEvaluation(String label) { this.label = label; }

    public String getLabel() { return label; }
}
