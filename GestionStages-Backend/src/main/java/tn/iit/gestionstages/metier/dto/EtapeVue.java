package tn.iit.gestionstages.metier.dto;

import java.time.Instant;
import tn.iit.gestionstages.metier.enums.*;

public record EtapeVue(Long id, Long stageId, int ordre, String libelle, EtatEtape etat,
                      Long derniereDeclarationId, Long declarationValideeId,
                      Long validateurId, Instant dateValidation) {}
