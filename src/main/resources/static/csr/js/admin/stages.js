import {element, etatStage, ficheStage, lien, tableauHistorique, tableauStages} from "../commun.js";
import {action, afficherMessage, apiAdmin, compteur, editeur, titre} from "./interface.js";

const page = "stages.html";
const destination = (id, vue = "detail") => `?vue=${vue}&id=${id}`;
const nomComplet = profil => `${profil.prenom} ${profil.nom}`;
const dates = [
    {nom: "dateDebut", label: "Date de début", type: "date"},
    {nom: "dateFin", label: "Date de fin", type: "date"}
];

async function formulaireStage(stage) {
    const [etudiants, entreprises] = await Promise.all([apiAdmin("etudiants"), apiAdmin("entreprises")]);
    const champs = [
        {nom: "etudiantId", label: "Étudiant", choix: etudiants.filter(e => e.actif || e.id === stage?.etudiantId)
            .map(e => [e.id, `${nomComplet(e)} (${e.matricule})`]), verrouille: stage?.etat === "EN_COURS"},
        {nom: "entrepriseId", label: "Entreprise", choix: entreprises.map(e => [e.id, e.raisonSociale])},
        {nom: "sujet", label: "Sujet", min: 3, max: 200}, ...dates
    ];
    return editeur({titrePage: stage ? "Modifier le stage" : "Ajouter un stage", champs, valeurs: stage,
        retour: stage ? destination(stage.id) : page, enregistrer: async donnees => {
            const resultat = await apiAdmin(stage ? `stages/${stage.id}` : "stages",
                {methode: stage ? "PUT" : "POST", donnees});
            window.location.assign(`${destination(resultat.id)}&enregistre`);
        }});
}

async function formulaireAffectation(stage) {
    const enseignants = await apiAdmin("enseignants");
    const choix = enseignants.filter(e => e.actif).map(e => [e.id, nomComplet(e)]);
    return editeur({titrePage: "Affectation de l’encadrant", champs: [{nom: "enseignantId", label: "Encadrant", choix}],
        retour: destination(stage.id), valeurs: stage, enregistrer: async donnees => {
            await apiAdmin(`stages/${stage.id}/affectation`, {methode: "PUT", donnees});
            window.location.assign(`${destination(stage.id)}&enregistre`);
        }});
}

function detail(stage, historique, rafraichir) {
    const {id, etat, enseignantId} = stage;
    const actions = element("div", "boutons actions");
    if (etat === "PLANIFIE" && enseignantId) {
        actions.append(action("Démarrer le stage", "btn btn-primary", async () => {
            await apiAdmin(`stages/${id}/demarrage`, {methode: "POST"});
            await rafraichir();
            afficherMessage("Stage démarré.");
        }, "Démarrer ce stage ? Il ne pourra plus être supprimé."));
    }
    if (etat !== "TERMINE") {
        actions.append(lien(enseignantId ? "Changer d’encadrant" : "Affecter un encadrant",
            destination(id, "affectation"), enseignantId ? "btn btn-default" : "btn btn-primary"));
        actions.append(lien("Modifier", destination(id, "modifier"), "btn btn-default"));
    }
    if (etat === "PLANIFIE") {
        actions.append(action("Supprimer", "btn btn-danger", async () => {
            await apiAdmin(`stages/${id}`, {methode: "DELETE"});
            window.location.assign(`${page}?supprime`);
        }, "Confirmer la suppression de ce stage ?"));
    }
    const enteteHistorique = element("div", "titre-section");
    enteteHistorique.append(element("h2", "", "Historique"),
        lien("Voir l’historique détaillé", destination(id, "historique")));
    return [lien("Retour à la liste des stages", page, "retour"),
        titre(stage.sujet, etatStage(etat), actions), ficheStage(stage),
        lien("Consulter l’état du stage", destination(id, "etat")), enteteHistorique, tableauHistorique(historique)];
}

export async function afficherStages(vue, id, rafraichir) {
    if (vue === "nouveau") return [await formulaireStage()];
    if (!id || !["detail", "modifier", "affectation", "etat", "historique"].includes(vue)) {
        const stages = await apiAdmin("stages");
        return [titre("Liste des stages", compteur(stages.length, "stage"),
            lien("Ajouter un stage", "?vue=nouveau", "btn btn-primary actions")),
            tableauStages(stages, stage => destination(stage.id), "Aucun stage enregistré.")];
    }
    const route = `stages/${id}`;
    const stage = await apiAdmin(route);
    const retour = lien("Retour au détail du stage", destination(id), "retour");
    if (vue === "modifier") return [await formulaireStage(stage)];
    if (vue === "affectation") return [await formulaireAffectation(stage)];
    if (vue === "etat") {
        const {etat} = await apiAdmin(`${route}/etat`);
        return [retour, titre("État du stage"), etatStage(etat), ficheStage(stage)];
    }
    const historique = await apiAdmin(`${route}/historique`);
    return vue === "historique" ? [retour, titre("Historique du stage"), tableauHistorique(historique, true)]
        : detail(stage, historique, rafraichir);
}
