package tn.iit.gestionstages.metier.dto;

import tn.iit.gestionstages.metier.enums.TypeObservation;

public record ObservationDonnees(TypeObservation type, String contenu) {}
