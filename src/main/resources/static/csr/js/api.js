const racine = new URL("../../", import.meta.url);
const api = new URL("api/", racine);
const mutations = new Set(["POST", "PUT", "DELETE"]);
let csrf;

export class ErreurApi extends Error {
    constructor(status, erreur = {}) {
        super(erreur.message || "Le service de suivi est indisponible.");
        this.status = status;
        this.code = erreur.code;
        this.champs = erreur.champs ?? {};
    }
}

export async function requete(chemin, {methode = "GET", donnees, signal} = {}) {
    const enTetes = new Headers({Accept: "application/json"});
    if (donnees !== undefined) {
        enTetes.set("Content-Type", "application/json");
    }
    if (mutations.has(methode)) {
        const jeton = csrf ?? await chargerCsrf();
        enTetes.set(jeton.headerName, jeton.token);
    }

    const reponse = await fetch(new URL(chemin, api), {
        method: methode,
        headers: enTetes,
        credentials: "same-origin",
        redirect: "error",
        cache: "no-store",
        signal,
        body: donnees === undefined ? undefined : JSON.stringify(donnees)
    });

    if (reponse.status === 204) {
        return undefined;
    }
    let contenu;
    if (reponse.headers.get("Content-Type")?.includes("application/json")) {
        try {
            contenu = await reponse.json();
        } catch {
            throw new ErreurApi(reponse.status);
        }
    }
    if (!reponse.ok) {
        if (reponse.status === 401 || contenu?.code === "CSRF_INVALIDE") csrf = undefined;
        throw new ErreurApi(reponse.status, contenu);
    }
    if (contenu === undefined) {
        throw new ErreurApi(reponse.status);
    }
    return contenu;
}

export async function chargerCsrf() {
    const jeton = await requete("auth/csr/csrf");
    if (typeof jeton?.headerName !== "string" || !jeton.headerName || typeof jeton.token !== "string" || !jeton.token) {
        throw new ErreurApi(503);
    }
    csrf = jeton;
    return jeton;
}

export async function connecter(donnees) {
    try {
        return await requete("auth/csr/login", {methode: "POST", donnees});
    } finally {
        csrf = undefined;
    }
}

export async function deconnecter() {
    await requete("auth/csr/logout", {methode: "POST"});
    csrf = undefined;
}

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

export function urlCsr(page) {
    return new URL(`csr/${page}`, racine);
}
