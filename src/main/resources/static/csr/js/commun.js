import {urlCsr} from "./api.js";

export const etats = {
    PLANIFIE: "Planifié", EN_COURS: "En cours", TERMINE: "Terminé",
    A_FAIRE: "À faire", SOUMISE: "Soumise", VALIDEE: "Validée"
};

const evenements = {
    CREATION_STAGE: "Création du stage", MODIFICATION_STAGE: "Modification du stage", AFFECTATION: "Affectation",
    REAFFECTATION: "Réaffectation", DEMARRAGE: "Démarrage", AJOUT_REUNION: "Ajout de réunion",
    MODIFICATION_REUNION: "Modification de réunion", SUPPRESSION_REUNION: "Suppression de réunion",
    AJOUT_OBSERVATION: "Ajout de retour", DECLARATION_AVANCEMENT: "Déclaration d’avancement",
    VALIDATION_ETAPE: "Validation d’étape", DEPOT_LIVRABLE: "Dépôt de livrable", CLOTURE_STAGE: "Clôture du stage"
};

const horlogeTunis = new Intl.DateTimeFormat("fr-FR", {
    timeZone: "Africa/Tunis", dateStyle: "short", timeStyle: "short"
});

export function element(balise, classe = "", texte) {
    const noeud = document.createElement(balise);
    if (classe) noeud.className = classe;
    if (texte != null) noeud.textContent = texte;
    return noeud;
}

export function bouton(texte, classe = "btn btn-default", type = "button") {
    const controle = element("button", classe, texte);
    controle.type = type;
    return controle;
}

export function lien(texte, adresse, classe = "") {
    const ancre = element("a", classe, texte);
    ancre.href = adresse;
    return ancre;
}

export function section(titre, ...contenu) {
    const zone = element("section", "csr-section");
    zone.append(element("div", "titre-section"), ...contenu);
    zone.firstElementChild.append(element("h2", "", titre));
    return zone;
}

export function vide(texte) {
    return element("p", "vide", texte);
}

export function texteLong(texte) {
    return element("p", "csr-texte", texte);
}

export function dateLocale(valeur) {
    return valeur ? valeur.slice(0, 10).split("-").reverse().join("/") : "—";
}

export function instantTunis(valeur) {
    return valeur ? horlogeTunis.format(new Date(valeur)) : "—";
}

export function reunionLocale(valeur) {
    return `${dateLocale(valeur)} à ${valeur.slice(11, 16)}`;
}

export function etatStage(etat) {
    return element("span", Object.hasOwn(etats, etat) ? `etat etat-${etat}` : "etat", etats[etat] ?? "—");
}

function progression(stage) {
    const indicateur = element("span", "etapes");
    for (let numero = 1; numero <= stage.nombreEtapes; numero++) {
        const barre = element("i", numero <= stage.nombreEtapesValidees ? "validee" : "");
        barre.setAttribute("aria-hidden", "true");
        indicateur.append(barre);
    }
    indicateur.append(element("span", "", `${stage.nombreEtapesValidees} / ${stage.nombreEtapes}`));
    return indicateur;
}

function etudiant(stage) {
    const identite = element("div", "", `${stage.prenomEtudiant} ${stage.nomEtudiant}`);
    identite.append(element("span", "secondaire", stage.matriculeEtudiant));
    return identite;
}

function encadrant(stage) {
    return stage.enseignantId == null ? "Non affecté" : `${stage.prenomEnseignant} ${stage.nomEnseignant}`;
}

function periode(stage) {
    return `${dateLocale(stage.dateDebut)} au ${dateLocale(stage.dateFin)}`;
}

export function tableau(titres, lignes, messageVide) {
    if (!lignes.length) return vide(messageVide);

    const conteneur = element("div", "tableau");
    const table = element("table", "table");
    const entete = table.createTHead().insertRow();
    for (const titre of titres) {
        const colonne = element("th", "", titre);
        colonne.scope = "col";
        entete.append(colonne);
    }
    const corps = table.createTBody();
    for (const ligne of lignes) {
        const rang = corps.insertRow();
        ligne.forEach((valeur, index) => {
            const cellule = rang.insertCell();
            cellule.dataset.titre = titres[index];
            cellule.append(valeur);
        });
    }
    conteneur.append(table);
    return conteneur;
}

export function tableauStages(stages, destination = stage => `#stage-${stage.id}`, messageVide = "Aucun stage à afficher.") {
    const titres = ["Sujet", "Étudiant", "Entreprise", "Encadrant", "Période", "État", "Étapes validées"];
    return tableau(titres, stages.map(stage => {
        const dates = element("div", "dates", dateLocale(stage.dateDebut));
        dates.append(element("span", "secondaire", `au ${dateLocale(stage.dateFin)}`));
        return [lien(stage.sujet, destination(stage), "principal"), etudiant(stage), stage.raisonSociale,
            encadrant(stage), dates, etatStage(stage.etat), progression(stage)];
    }), messageVide);
}

export function ficheStage(stage) {
    const fiche = element("dl", "panel panel-default fiche");
    for (const [titre, valeur] of [
        ["Étudiant", etudiant(stage)], ["Entreprise", stage.raisonSociale], ["Encadrant", encadrant(stage)],
        ["Période", periode(stage)], ["Étapes validées", progression(stage)]
    ]) {
        const ligne = element("div");
        const definition = element("dd");
        definition.append(valeur);
        ligne.append(element("dt", "", titre), definition);
        fiche.append(ligne);
    }
    return fiche;
}

export function tableauHistorique(historique, complet = false) {
    const titres = ["Date", "Événement", "Auteur", "Détail"];
    if (complet) titres.push("Ancien état");
    titres.push(complet ? "Nouvel état" : "État du stage");
    return tableau(titres, historique.map(entree => [
        instantTunis(entree.dateEvenement), evenements[entree.evenement] ?? entree.evenement,
        entree.auteur, entree.detail ?? "—",
        ...(complet ? [entree.ancienEtat ? etatStage(entree.ancienEtat) : "—"] : []),
        entree.nouvelEtat ? etatStage(entree.nouvelEtat) : "Inchangé"
    ]), "Aucun événement enregistré.");
}

export function lienLivrable(adresse) {
    if (!adresse) return undefined;
    try {
        const url = new URL(adresse);
        if (url.protocol === "https:" || url.protocol === "http:") {
            return lien("Ouvrir le lien du livrable", url);
        }
    } catch {
        // Un lien historique invalide reste en lecture seule.
    }
    return undefined;
}

export function encadrerPage(accueil, deconnecter, rubriques = [[
    document.body.dataset.role === "ENSEIGNANT" ? "Stages encadrés" : "Mes stages", accueil, true
]]) {
    const entete = element("header", "entete");
    const contenu = element("div", "container entete-contenu");
    const marque = lien("GestionStages", accueil, "marque");
    const signe = element("span", "marque-signe");
    signe.setAttribute("aria-hidden", "true");
    signe.append(element("i"), element("i"), element("i"));
    marque.prepend(signe);

    const nav = element("nav");
    nav.setAttribute("aria-label", "Navigation principale");
    const liste = element("ul", "rubriques");
    for (const [texte, adresse, active] of rubriques) {
        const rubrique = element("li", active ? "active" : "");
        const lienRubrique = lien(texte, adresse);
        if (active) lienRubrique.setAttribute("aria-current", "page");
        rubrique.append(lienRubrique);
        liste.append(rubrique);
    }
    nav.append(liste);

    const actions = element("div", "compte");
    const quitter = bouton("Se déconnecter", "btn btn-sm");
    quitter.addEventListener("click", async () => {
        quitter.disabled = true;
        try {
            await deconnecter();
        } finally {
            quitter.disabled = false;
        }
    });
    actions.append(quitter);
    contenu.append(marque, nav, actions);
    entete.append(contenu);
    document.body.prepend(entete);

    const pied = element("footer", "pied");
    const texte = element("div", "container");
    texte.append(element("small", "", "GestionStages — Gestion des stages et du suivi des étudiants"));
    pied.append(texte);
    document.body.append(pied);
    return entete;
}

export function allerConnexion() {
    window.location.replace(urlCsr("connexion.html"));
}
