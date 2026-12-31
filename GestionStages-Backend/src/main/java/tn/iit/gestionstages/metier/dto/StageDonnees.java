package tn.iit.gestionstages.metier.dto;

import java.time.LocalDate;

public record StageDonnees(Long etudiantId, Long entrepriseId, String sujet,
                           LocalDate dateDebut, LocalDate dateFin) {}
