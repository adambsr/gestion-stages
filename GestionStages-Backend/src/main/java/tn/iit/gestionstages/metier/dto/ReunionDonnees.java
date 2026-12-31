package tn.iit.gestionstages.metier.dto;

import java.time.LocalDateTime;

public record ReunionDonnees(LocalDateTime dateHeure, String objet, String compteRendu) {}
