import {
    bouton, element, etats, etatStage, ficheStage, instantTunis, lien, lienLivrable, reunionLocale,
    section, tableauHistorique, tableauStages, texteLong, vide
} from "../commun.js";
import {formulaireDeclaration, formulaireLivrable, formulaireObservation, formulaireReunion} from "./formulaires.js";

export function vueListe(stages, enseignant) {
    const bloc = element("div");
    const titre = element("div", "titre-page");
    titre.append(element("h1", "", enseignant ? "Stages encadrés" : "Mes stages"));
    bloc.append(titre);
    if (enseignant) {
        bloc.append(tableauStages(stages));
    } else {
        const courant = stages.filter(stage => stage.etat !== "TERMINE");
        const anciens = stages.filter(stage => stage.etat === "TERMINE");
        bloc.append(section("Stage courant", tableauStages(courant)), section("Anciens stages", tableauStages(anciens)));
    }
    return bloc;
}

function encart(titre, texte) {
    const bloc = element("article", "panel panel-default");
    const contenu = element("div", "panel-body");
    bloc.append(element("h3", "panel-heading", titre), contenu);
    if (texte) contenu.append(texteLong(texte));
    return {bloc, contenu};
}

function afficherReunions(reunions, agir, modifiable) {
    const liste = reunions.map(reunion => {
        const {bloc, contenu} = encart(reunion.objet);
        contenu.append(element("p", "secondaire", `${reunionLocale(reunion.dateHeure)} — ${reunion.auteur}`));
        if (reunion.compteRendu) contenu.append(texteLong(reunion.compteRendu));

        if (modifiable) {
            const edition = element("details");
            edition.append(element("summary", "", "Modifier la réunion"), formulaireReunion(
                (donnees, boutonActif) => agir(`reunions/${reunion.id}`, "PUT", donnees, boutonActif, "Réunion modifiée."),
                reunion));
            const supprimer = bouton("Supprimer la réunion", "btn btn-danger btn-sm");
            supprimer.addEventListener("click", () => {
                if (window.confirm("Confirmer la suppression de cette réunion ?")) {
                    agir(`reunions/${reunion.id}`, "DELETE", undefined, supprimer, "Réunion supprimée.");
                }
            });
            const actions = element("div", "csr-actions");
            actions.append(edition, supprimer);
            contenu.append(actions);
        }
        return bloc;
    });
    if (liste.length === 0) liste.push(vide("Aucune réunion planifiée."));
    if (modifiable) liste.push(formulaireReunion((donnees, boutonActif) =>
        agir("reunions", "POST", donnees, boutonActif, "Réunion ajoutée.")));
    return section("Réunions de suivi", ...liste);
}

function afficherObservations(observations, agir, modifiable) {
    const titres = {OBSERVATION: "Observation", RECOMMANDATION: "Recommandation"};
    const liste = observations.map(retour => {
        const {bloc, contenu} = encart(titres[retour.type], retour.contenu);
        contenu.prepend(element("p", "secondaire", `${retour.auteur} — ${instantTunis(retour.dateCreation)}`));
        return bloc;
    });
    if (!liste.length) liste.push(vide("Aucun retour publié."));
    if (modifiable) liste.push(formulaireObservation((donnees, boutonActif) =>
        agir("observations", "POST", donnees, boutonActif, "Retour publié.")));
    return section("Observations et recommandations", ...liste);
}

function afficherLivrables(livrables, agir, modifiable) {
    const liste = livrables.map(livrable => {
        const {bloc, contenu} = encart(livrable.titre, livrable.description);
        contenu.prepend(element("p", "secondaire", `Déposé le ${instantTunis(livrable.dateDepot)}`));
        const ancre = lienLivrable(livrable.lien);
        if (ancre) contenu.append(ancre);
        return bloc;
    });
    if (!liste.length) liste.push(vide("Aucun livrable déposé."));
    if (modifiable) liste.push(formulaireLivrable((donnees, boutonActif) =>
        agir("livrables", "POST", donnees, boutonActif, "Livrable déposé.")));
    return section("Livrables", ...liste);
}

function afficherDeclarations(etape, versions, agir, peutValider) {
    if (!versions.length) return [vide("Aucune déclaration pour cette étape.")];

    return versions.map(declaration => {
        const dernier = declaration.id === etape.derniereDeclarationId;
        const valide = declaration.id === etape.declarationValideeId;
        const contexte = valide ? " — Validée" : dernier ? " — Dernière version" : "";
        const version = element("details", "csr-declaration");
        version.append(element("summary", "", `Version du ${instantTunis(declaration.dateDeclaration)}${contexte}`),
            texteLong(declaration.description));
        if (peutValider && dernier) {
            version.open = true;
            const valider = bouton("Valider cette version", "btn btn-primary");
            valider.addEventListener("click", () => {
                if (window.confirm("Valider la version de la déclaration actuellement affichée ?")) {
                    agir(`etapes/${etape.id}/validation`, "POST", {declarationId: declaration.id},
                        valider, "Étape validée.");
                }
            });
            version.append(valider);
        }
        return version;
    });
}

function afficherProgression(suivi, agir, enseignant, ouvert) {
    const prochaine = suivi.etapes.find(etape => etape.etat !== "VALIDEE");
    const panneaux = suivi.etapes.map((etape, index) => {
        const {bloc, contenu} = encart(`${etape.ordre}. ${etape.libelle}`);
        contenu.append(element("p", "", etats[etape.etat] ?? "—"));
        if (etape.dateValidation) {
            contenu.append(element("p", "secondaire", `Validée le ${instantTunis(etape.dateValidation)}`));
        }
        const enCours = ouvert && etape.id === prochaine?.id;
        contenu.append(...afficherDeclarations(etape, suivi.declarations[index], agir,
            enseignant && enCours && etape.etat === "SOUMISE"));
        if (!enseignant && enCours) {
            contenu.append(formulaireDeclaration(etape, (donnees, boutonActif) =>
                agir(`etapes/${etape.id}/avancements`, "POST", donnees, boutonActif, "Déclaration déposée.")));
        }
        return bloc;
    });
    return section("Étapes de progression", ...panneaux);
}

export function vueSuivi(suivi, enseignant, agir) {
    const bloc = element("div");
    const titre = element("div", "titre-page");
    const ouvert = suivi.etat === "EN_COURS";
    titre.append(element("h1", "coupable", suivi.stage.sujet), etatStage(suivi.etat));
    bloc.append(lien("Retour à la liste des stages", "#stages", "retour"), titre, ficheStage(suivi.stage));
    if (!ouvert) bloc.append(element("p", "secondaire", "Ce stage est en lecture seule."));
    if (enseignant) {
        bloc.append(afficherReunions(suivi.reunions, agir, ouvert), afficherObservations(suivi.observations, agir, ouvert),
            afficherProgression(suivi, agir, true, ouvert), afficherLivrables(suivi.livrables, agir, false));
    } else {
        bloc.append(afficherProgression(suivi, agir, false, ouvert), afficherLivrables(suivi.livrables, agir, ouvert),
            afficherObservations(suivi.observations, agir, false), afficherReunions(suivi.reunions, agir, false));
    }
    bloc.append(section("Historique", tableauHistorique(suivi.historique)));
    return bloc;
}
