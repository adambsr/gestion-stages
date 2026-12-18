package tn.iit.gestionstages.metier.dto;

import tn.iit.gestionstages.metier.enums.*;

public record StatistiquesStages(long total, long planifies, long enCours,
                                 long termines, long affectes, long sansEncadrant) {}
