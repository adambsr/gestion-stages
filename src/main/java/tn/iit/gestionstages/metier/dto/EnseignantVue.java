package tn.iit.gestionstages.metier.dto;

import tn.iit.gestionstages.metier.enums.*;

public record EnseignantVue(Long id, Long compteId, String nom, String prenom,
                           String email, String specialite, boolean actif) {}
