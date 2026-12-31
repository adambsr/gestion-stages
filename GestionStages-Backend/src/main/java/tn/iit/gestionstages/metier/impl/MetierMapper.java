package tn.iit.gestionstages.metier.impl;

import org.springframework.stereotype.Component;
import tn.iit.gestionstages.metier.dto.*;
import tn.iit.gestionstages.model.*;

/**
 * Mapping de lecture sans requete ni decision metier.
 * Les associations utiles doivent etre chargees dans la transaction appelante.
 */
@Component
public class MetierMapper {

    public CompteVue versVue(Compte compte) {
        return new CompteVue(compte.getId(), compte.getEmail(), compte.getRole(), compte.isActif());
    }

    public EtudiantVue versVue(Etudiant etudiant) {
        Compte compte = etudiant.getCompte();
        return new EtudiantVue(etudiant.getId(), compte.getId(), etudiant.getMatricule(),
                etudiant.getNom(), etudiant.getPrenom(), compte.getEmail(), etudiant.getClasse(),
                compte.isActif());
    }

    public EnseignantVue versVue(Enseignant enseignant) {
        Compte compte = enseignant.getCompte();
        return new EnseignantVue(enseignant.getId(), compte.getId(), enseignant.getNom(),
                enseignant.getPrenom(), compte.getEmail(), enseignant.getSpecialite(), compte.isActif());
    }

    public EntrepriseVue versVue(Entreprise entreprise) {
        return new EntrepriseVue(entreprise.getId(), entreprise.getRaisonSociale(),
                entreprise.getAdresse(), entreprise.getEmail(), entreprise.getTelephone());
    }

    public StageVue versVue(Stage stage, int nombreEtapesValidees, int nombreEtapes) {
        Etudiant etudiant = stage.getEtudiant();
        Enseignant enseignant = stage.getEnseignant();
        return new StageVue(stage.getId(), etudiant.getId(), etudiant.getMatricule(),
                etudiant.getNom(), etudiant.getPrenom(), stage.getEntreprise().getId(),
                stage.getEntreprise().getRaisonSociale(), enseignant == null ? null : enseignant.getId(),
                enseignant == null ? null : enseignant.getNom(),
                enseignant == null ? null : enseignant.getPrenom(), stage.getSujet(),
                stage.getDateDebut(), stage.getDateFin(), stage.getEtat(),
                nombreEtapesValidees, nombreEtapes);
    }

    public EtapeVue versVue(EtapeProgression etape, Long derniereDeclarationId) {
        return new EtapeVue(etape.getId(), etape.getStage().getId(), etape.getOrdre(),
                etape.getLibelle(), etape.getEtat(), derniereDeclarationId,
                etape.getDeclarationValidee() == null ? null : etape.getDeclarationValidee().getId(),
                etape.getValidateur() == null ? null : etape.getValidateur().getId(),
                etape.getDateValidation());
    }

    public DeclarationVue versVue(DeclarationAvancement declaration) {
        return new DeclarationVue(declaration.getId(), declaration.getEtape().getStage().getId(),
                declaration.getEtape().getId(), declaration.getEtudiant().getId(),
                declaration.getDescription(), declaration.getDateDeclaration());
    }

    public ReunionVue versVue(ReunionSuivi reunion) {
        return new ReunionVue(reunion.getId(), reunion.getStage().getId(),
                reunion.getEnseignant().getId(), auteur(reunion.getEnseignant()),
                reunion.getDateHeure(), reunion.getObjet(), reunion.getCompteRendu());
    }

    public ObservationVue versVue(Observation observation) {
        return new ObservationVue(observation.getId(), observation.getStage().getId(),
                observation.getEnseignant().getId(), auteur(observation.getEnseignant()),
                observation.getType(), observation.getContenu(), observation.getDateCreation());
    }

    public LivrableVue versVue(Livrable livrable) {
        return new LivrableVue(livrable.getId(), livrable.getStage().getId(),
                livrable.getEtudiant().getId(), livrable.getTitre(), livrable.getDescription(),
                livrable.getLien(), livrable.getDateDepot());
    }

    public HistoriqueVue versVue(HistoriqueStage historique, String auteur) {
        return new HistoriqueVue(historique.getId(), historique.getStage().getId(),
                historique.getEvenement(), auteur, historique.getAuteur().getRole(),
                historique.getDateEvenement(), historique.getDetail(),
                historique.getAncienEtat(), historique.getNouvelEtat());
    }

    private String auteur(Enseignant enseignant) {
        return enseignant.getPrenom() + " " + enseignant.getNom();
    }
}
