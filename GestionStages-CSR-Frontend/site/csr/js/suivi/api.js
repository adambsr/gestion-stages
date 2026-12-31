import {requete} from "../api.js";

export function lireStages(signal) {
    return requete("stages", {signal});
}

export async function lireSuivi(id, signal) {
    const base = `stages/${id}`;
    const lire = (suffixe = "") => requete(base + suffixe, {signal});
    const stage = await lire();
    const [etat, etapes, reunions, observations, livrables, historique] = await Promise.all([
        lire("/etat"), lire("/etapes"), lire("/reunions"),
        lire("/observations"), lire("/livrables"), lire("/historique")
    ]);
    const declarations = await Promise.all(etapes.map(etape => lire(`/etapes/${etape.id}/avancements`)));
    return {stage, etat: etat.etat, etapes, reunions, observations, livrables, historique, declarations};
}

export function modifierSuivi(stageId, chemin, methode, donnees) {
    return requete(`stages/${stageId}/${chemin}`, {methode, donnees});
}
