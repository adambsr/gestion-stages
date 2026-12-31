package tn.iit.gestionstages.metier.dto;

import tn.iit.gestionstages.metier.enums.*;

public record CompteVue(Long id, String email, Role role, boolean actif) {}
