import {deconnecter, urlCsr} from "../api.js";
import {allerConnexion, element, encadrerPage} from "../commun.js";
import {afficherMessage, apiAdmin, contenu, signaler, titre} from "./interface.js";
import {afficherReferentiel} from "./referentiels.js";
import {afficherStages} from "./stages.js";

const rubrique = document.body.dataset.rubrique;
const params = new URLSearchParams(window.location.search);
const vue = params.get("vue");
const valeurId = params.get("id");
const id = /^[1-9]\d*$/.test(valeurId ?? "") ? valeurId : undefined;
const rubriques = Object.entries({stages: "Stages", etudiants: "Étudiants", enseignants: "Enseignants",
    entreprises: "Entreprises", statistiques: "Statistiques"});

async function statistiques() {
    const chiffres = await apiAdmin("statistiques");
    const section = element("section", "panel panel-default indicateurs");
    const total = element("p", "total");
    total.append(element("strong", "", chiffres.total), chiffres.total === 1 ? " stage au total" : " stages au total");
    section.append(total);
    for (const [libelle, categories] of [
        ["Par état", [["Planifiés", "planifies", "planifie"], ["En cours", "enCours", "en-cours"],
            ["Terminés", "termines", "termine"]]],
        ["Encadrement", [["Avec encadrant", "affectes", "affecte"],
            ["Sans encadrant", "sansEncadrant", "sans-encadrant"]]]
    ]) {
        const barre = element("div", "repartition");
        barre.setAttribute("aria-hidden", "true");
        const liste = element("dl");
        for (const [texte, cle, classe] of categories) {
            const part = element("i", `part-${classe}`);
            part.style.flexGrow = chiffres[cle];
            barre.append(part);
            const libelle = element("dt");
            libelle.append(element("i", `part-${classe}`), texte);
            const item = element("div");
            item.append(libelle, element("dd", "", chiffres[cle]));
            liste.append(item);
        }
        section.append(element("h2", "", libelle));
        if (chiffres.total > 0) section.append(barre);
        section.append(liste);
    }
    return [titre("Statistiques des stages"), section];
}

async function afficher() {
    contenu.setAttribute("aria-busy", "true");
    try {
        const vueCourante = vue === "modifier" && !id ? undefined : vue;
        let elements;
        if (rubrique === "statistiques") elements = await statistiques();
        else if (rubrique === "stages") elements = await afficherStages(vueCourante, id, afficher);
        else elements = await afficherReferentiel(rubrique, vueCourante, id, afficher);
        contenu.replaceChildren(...elements);
    } finally {
        contenu.setAttribute("aria-busy", "false");
    }
}

const navigation = encadrerPage(urlCsr("admin/stages.html"), async () => {
    try { await deconnecter(); allerConnexion(); }
    catch (erreur) { signaler(erreur); }
}, rubriques.map(([cle, label]) => [label, `${cle}.html`, cle === rubrique]));

Promise.all([afficher(), apiAdmin("compte")]).then(([, compte]) => {
    navigation.querySelector(".compte").prepend(element("span", "", compte.email));
    if (params.has("enregistre")) afficherMessage("Enregistrement effectué.");
    if (params.has("supprime")) afficherMessage("Stage supprimé.");
}).catch(erreur => {
    contenu.replaceChildren(titre("Administration"));
    signaler(erreur);
});
