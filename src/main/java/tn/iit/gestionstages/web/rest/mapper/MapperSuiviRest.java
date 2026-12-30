package tn.iit.gestionstages.web.rest.mapper;

import tn.iit.gestionstages.metier.dto.AvancementDonnees;
import tn.iit.gestionstages.metier.dto.DeclarationVue;
import tn.iit.gestionstages.metier.dto.EtapeVue;
import tn.iit.gestionstages.metier.dto.HistoriqueVue;
import tn.iit.gestionstages.metier.dto.LivrableDonnees;
import tn.iit.gestionstages.metier.dto.LivrableVue;
import tn.iit.gestionstages.metier.dto.ObservationDonnees;
import tn.iit.gestionstages.metier.dto.ObservationVue;
import tn.iit.gestionstages.metier.dto.ReunionDonnees;
import tn.iit.gestionstages.metier.dto.ReunionVue;
import tn.iit.gestionstages.metier.dto.StageVue;
import tn.iit.gestionstages.web.rest.dto.request.AvancementRequest;
import tn.iit.gestionstages.web.rest.dto.request.LivrableRequest;
import tn.iit.gestionstages.web.rest.dto.request.ObservationRequest;
import tn.iit.gestionstages.web.rest.dto.request.ReunionRequest;
import tn.iit.gestionstages.web.rest.dto.response.DeclarationResponse;
import tn.iit.gestionstages.web.rest.dto.response.EtapeResponse;
import tn.iit.gestionstages.web.rest.dto.response.HistoriqueResponse;
import tn.iit.gestionstages.web.rest.dto.response.LivrableResponse;
import tn.iit.gestionstages.web.rest.dto.response.ObservationResponse;
import tn.iit.gestionstages.web.rest.dto.response.ReunionResponse;
import tn.iit.gestionstages.web.rest.dto.response.StageResponse;

public final class MapperSuiviRest {
    private MapperSuiviRest() {
    }

    public static ReunionDonnees versDonnees(ReunionRequest requete) {
        return new ReunionDonnees(requete.dateHeure(), requete.objet(), requete.compteRendu());
    }

    public static ObservationDonnees versDonnees(ObservationRequest requete) {
        return new ObservationDonnees(requete.type(), requete.contenu());
    }

    public static AvancementDonnees versDonnees(AvancementRequest requete) {
        return new AvancementDonnees(requete.description());
    }

    public static LivrableDonnees versDonnees(LivrableRequest requete) {
        return new LivrableDonnees(requete.titre(), requete.description(), requete.lien());
    }

    public static DeclarationResponse versReponse(DeclarationVue vue) {
        return new DeclarationResponse(vue.id(), vue.stageId(), vue.etapeId(), vue.etudiantId(),
                vue.description(), vue.dateDeclaration());
    }

    public static EtapeResponse versReponse(EtapeVue vue) {
        return new EtapeResponse(vue.id(), vue.stageId(), vue.ordre(), vue.libelle(), vue.etat(),
                vue.derniereDeclarationId(), vue.declarationValideeId(), vue.validateurId(),
                vue.dateValidation());
    }

    public static HistoriqueResponse versReponse(HistoriqueVue vue) {
        return new HistoriqueResponse(vue.id(), vue.stageId(), vue.evenement(), vue.auteur(),
                vue.roleAuteur(), vue.dateEvenement(), vue.detail(), vue.ancienEtat(), vue.nouvelEtat());
    }

    public static LivrableResponse versReponse(LivrableVue vue) {
        return new LivrableResponse(vue.id(), vue.stageId(), vue.etudiantId(), vue.titre(),
                vue.description(), vue.lien(), vue.dateDepot());
    }

    public static ObservationResponse versReponse(ObservationVue vue) {
        return new ObservationResponse(vue.id(), vue.stageId(), vue.enseignantId(), vue.auteur(),
                vue.type(), vue.contenu(), vue.dateCreation());
    }

    public static ReunionResponse versReponse(ReunionVue vue) {
        return new ReunionResponse(vue.id(), vue.stageId(), vue.enseignantId(), vue.auteur(),
                vue.dateHeure(), vue.objet(), vue.compteRendu());
    }

    public static StageResponse versReponse(StageVue vue) {
        return new StageResponse(vue.id(), vue.etudiantId(), vue.matriculeEtudiant(), vue.nomEtudiant(),
                vue.prenomEtudiant(), vue.entrepriseId(), vue.raisonSociale(), vue.enseignantId(),
                vue.nomEnseignant(), vue.prenomEnseignant(), vue.sujet(), vue.dateDebut(), vue.dateFin(),
                vue.etat(), vue.nombreEtapesValidees(), vue.nombreEtapes());
    }
}
