package tn.iit.gestionstages.metier.dto;

import tn.iit.gestionstages.metier.enums.*;

public record EtudiantVue(Long id, Long compteId, String matricule, String nom,
                         String prenom, String email, String classe, boolean actif) {}
