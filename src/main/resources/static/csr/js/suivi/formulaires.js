import {bouton, element} from "../commun.js";

function champ(formulaire, {nom, libelle, type = "text", requis = false, valeur = "", max, choix}) {
    const groupe = element("div", "form-group");
    const id = `${formulaire.id}-${nom}`;
    const label = element("label", "intitule", libelle);
    label.htmlFor = id;
    const balise = choix ? "select" : type === "textarea" ? "textarea" : "input";
    const controle = element(balise, "form-control");
    if (balise === "input") controle.type = type;
    if (type === "datetime-local") controle.step = "1";
    if (choix) {
        for (const [code, texte] of choix) {
            const option = element("option", "", texte);
            option.value = code;
            controle.append(option);
        }
    }
    controle.id = id;
    controle.name = nom;
    controle.required = requis;
    controle.value = valeur ?? "";
    if (max != null) controle.maxLength = max;
    groupe.append(label, controle);
    formulaire.append(groupe);
}

function donneesFormulaire(formulaire) {
    return Object.fromEntries(Array.from(new FormData(formulaire), ([nom, valeur]) => [nom, valeur.trim() || null]));
}

function formulaire(id, libelle, champs, soumettre) {
    const form = element("form", "csr-formulaire");
    form.id = id;
    champs.forEach(definition => champ(form, definition));
    const valider = bouton(libelle, "btn btn-primary", "submit");
    form.append(valider);
    form.addEventListener("submit", evenement => {
        evenement.preventDefault();
        soumettre(donneesFormulaire(form), valider);
    });
    return form;
}

export function formulaireReunion(soumettre, reunion) {
    return formulaire(reunion ? `reunion-${reunion.id}` : "nouvelle-reunion",
        reunion ? "Enregistrer la réunion" : "Ajouter la réunion", [
            {nom: "dateHeure", libelle: "Date et heure à Tunis", type: "datetime-local",
                valeur: reunion?.dateHeure, requis: true},
            {nom: "objet", libelle: "Objet", valeur: reunion?.objet, requis: true, max: 150},
            {nom: "compteRendu", libelle: "Compte rendu", type: "textarea", valeur: reunion?.compteRendu, max: 4000}
        ], soumettre);
}

export function formulaireObservation(soumettre) {
    return formulaire("nouvelle-observation", "Publier le retour", [
        {nom: "type", libelle: "Type", requis: true, valeur: "OBSERVATION",
            choix: [["OBSERVATION", "Observation"], ["RECOMMANDATION", "Recommandation"]]},
        {nom: "contenu", libelle: "Contenu", type: "textarea", requis: true, max: 4000}
    ], soumettre);
}

export function formulaireDeclaration(etape, soumettre) {
    return formulaire(`declaration-${etape.id}`, etape.derniereDeclarationId ? "Déposer une révision" : "Déclarer l’avancement", [
        {nom: "description", libelle: "Avancement", type: "textarea", requis: true, max: 4000}
    ], soumettre);
}

export function formulaireLivrable(soumettre) {
    const form = formulaire("nouveau-livrable", "Déposer le livrable", [
        {nom: "titre", libelle: "Titre", requis: true, max: 150},
        {nom: "description", libelle: "Description", type: "textarea", max: 4000},
        {nom: "lien", libelle: "Lien HTTP ou HTTPS", type: "url", max: 2048}
    ], soumettre);
    form.prepend(element("p", "secondaire", "Renseignez une description, un lien ou les deux."));
    return form;
}
