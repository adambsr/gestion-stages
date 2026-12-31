package tn.iit.gestionstages.metier.dto;

import tn.iit.gestionstages.metier.enums.*;

public record EntrepriseVue(Long id, String raisonSociale, String adresse,
                           String email, String telephone) {}
