import {chargerCsrf, deconnecter, ErreurApi} from "../api.js";
import {lireStages, lireSuivi, modifierSuivi} from "./api.js";
import {allerConnexion, bouton, element, encadrerPage, vide} from "../commun.js";
import {vueListe, vueSuivi} from "./vues.js";

const application = document.querySelector("#application");
const enseignant = document.body.dataset.role === "ENSEIGNANT";
const titreListe = enseignant ? "Stages encadrés" : "Mes stages";
const message = element("div", "alert");
const contenu = element("div");
let lecture;
let operationEnCours = false;

message.hidden = true;
application.replaceChildren(message, contenu);
encadrerPage("#stages", quitter);

function informer(texte, erreur = false) {
    message.className = `alert ${erreur ? "alert-danger" : "alert-success"}`;
    message.setAttribute("role", erreur ? "alert" : "status");
    message.textContent = texte;
    message.hidden = false;
}

function texteErreur(exception) {
    if (!(exception instanceof ErreurApi)) return "Le service de suivi est indisponible.";
    const champs = Object.values(exception.champs ?? {});
    return champs.length ? champs.join(" ") : exception.message || "Le service de suivi est indisponible.";
}

async function traiterErreur(exception) {
    if (exception.status === 401 || exception.code === "NON_AUTHENTIFIE") {
        allerConnexion();
        return;
    }
    if (exception.code === "CSRF_INVALIDE") {
        try {
            await chargerCsrf();
        } catch (erreurCsrf) {
            if (erreurCsrf.status === 401) allerConnexion();
            else informer("La protection de la requête est indisponible. Rechargez la page.", true);
            return;
        }
        informer("Vérifiez les données, puis soumettez à nouveau votre demande.", true);
        return;
    }
    informer(texteErreur(exception), true);
}

function selection() {
    return /^#stage-([1-9][0-9]*)$/.exec(window.location.hash)?.[1];
}

function chargement() {
    const indication = vide("Chargement…");
    indication.setAttribute("role", "status");
    contenu.replaceChildren(element("h1", "", titreListe), indication);
}

async function rafraichir({conserverMessage = false} = {}) {
    lecture?.abort();
    const controle = new AbortController();
    lecture = controle;
    const id = selection();
    if (!conserverMessage) message.hidden = true;
    chargement();
    try {
        const vue = id
            ? vueSuivi(await lireSuivi(id, controle.signal), enseignant,
                (chemin, methode, donnees, boutonActif, succes) => agir(id, chemin, methode, donnees, boutonActif, succes))
            : vueListe(await lireStages(controle.signal), enseignant);
        if (lecture === controle) contenu.replaceChildren(vue);
    } catch (exception) {
        if (lecture !== controle || controle.signal.aborted) return;
        if (id && (exception.status === 403 || exception.status === 404)) {
            window.history.replaceState(null, "", "#stages");
            informer(texteErreur(exception), true);
            await rafraichir({conserverMessage: true});
            return;
        }
        const reessayer = bouton("Réessayer");
        reessayer.addEventListener("click", initialiser);
        contenu.replaceChildren(element("h1", "", titreListe), reessayer);
        await traiterErreur(exception);
    }
}

async function agir(id, chemin, methode, donnees, boutonActif, succes) {
    if (operationEnCours || id !== selection()) return;
    operationEnCours = true;
    boutonActif.disabled = true;
    message.hidden = true;
    try {
        await modifierSuivi(id, chemin, methode, donnees);
        if (id === selection()) {
            informer(succes);
            await rafraichir({conserverMessage: true});
        }
    } catch (exception) {
        if (exception.status === 401 || id === selection()) {
            await traiterErreur(exception);
        }
        if (id === selection() && (exception.status === 403 && exception.code === "ACCES_INTERDIT")) {
            window.history.replaceState(null, "", "#stages");
            await rafraichir({conserverMessage: true});
        } else if (id === selection() && exception.status === 409) {
            await rafraichir({conserverMessage: true});
        }
    } finally {
        operationEnCours = false;
        boutonActif.disabled = false;
    }
}

async function quitter() {
    try {
        await deconnecter();
        allerConnexion();
    } catch (exception) {
        await traiterErreur(exception);
    }
}

let initialise = false;
async function initialiser() {
    chargement();
    try {
        await chargerCsrf();
        initialise = true;
        await rafraichir();
    } catch (exception) {
        if (exception.status === 401) {
            allerConnexion();
            return;
        }
        const reessayer = bouton("Réessayer");
        reessayer.addEventListener("click", initialiser);
        contenu.replaceChildren(element("h1", "", titreListe), reessayer);
        informer("Le service d’authentification CSR est indisponible.", true);
    }
}

window.addEventListener("hashchange", () => {
    if (initialise) rafraichir();
});
initialiser();
