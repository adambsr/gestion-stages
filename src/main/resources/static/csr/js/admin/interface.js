import {requete} from "../api.js";
import {allerConnexion, bouton, element, lien} from "../commun.js";

export const apiAdmin = (route, options) => requete(`admin/${route}`, options);
export const contenu = document.querySelector("#contenu");
const message = document.querySelector("#message");

export function titre(texte, ...actions) {
    const zone = element("div", "titre-page");
    zone.append(element("h1", "coupable", texte), ...actions.filter(Boolean));
    return zone;
}

export function compteur(nombre, nom) {
    return nombre ? element("span", "compteur", `${nombre} ${nom}${nombre === 1 ? "" : "s"}`) : null;
}

export function afficherMessage(texte, erreur = false) {
    message.textContent = texte;
    message.className = `alert ${erreur ? "alert-danger" : "alert-success"}`;
    message.hidden = false;
}

export function signaler(erreur) {
    if (erreur.status === 401) {
        allerConnexion();
        return;
    }
    afficherMessage(erreur.code === "CSRF_INVALIDE"
        ? "Le formulaire a expiré. Soumettez-le de nouveau."
        : erreur.message || "L’opération a échoué.", true);
}

export function action(texte, classe, op, confirmation) {
    const controle = bouton(texte, classe);
    controle.addEventListener("click", async () => {
        if (confirmation && !window.confirm(confirmation)) return;
        controle.disabled = true;
        try { await op(); }
        catch (erreur) { signaler(erreur); }
        finally { controle.disabled = false; }
    });
    return controle;
}

export function editeur({titrePage, champs, valeurs = {}, retour, enregistrer}) {
    const zone = element("div", "formulaire");
    const formulaire = element("form", "panel panel-default");
    const grille = element("div", "champs");
    const messages = new Map();
    for (const {nom, label, type = "text", requis = true, max, min, choix, verrouille} of champs) {
        const groupe = element("div", "form-group");
        const etiquette = element("label", "", label);
        const controle = element(choix ? "select" : "input", "form-control");
        const erreur = element("p", "text-danger");
        controle.id = nom;
        controle.name = nom;
        etiquette.htmlFor = nom;
        erreur.id = `${nom}-erreur`;
        controle.setAttribute("aria-describedby", erreur.id);
        controle.required = requis;
        if (choix) {
            const vide = element("option", "", "Sélectionner…");
            vide.value = "";
            controle.append(vide);
            for (const [id, texte] of choix) {
                const option = element("option", "", texte);
                option.value = id;
                controle.append(option);
            }
        } else {
            controle.type = type;
            if (max) controle.maxLength = max;
            if (min) controle.minLength = min;
            if (type === "password") controle.autocomplete = "new-password";
        }
        controle.value = valeurs[nom] ?? "";
        controle.disabled = Boolean(verrouille);
        messages.set(nom, erreur);
        groupe.append(etiquette, controle, erreur);
        grille.append(groupe);
    }
    const valider = bouton("Enregistrer", "btn btn-primary", "submit");
    const commandes = element("div", "boutons");
    commandes.append(valider, lien("Annuler", retour, "btn btn-default"));
    formulaire.append(grille, commandes);
    formulaire.addEventListener("submit", async evenement => {
        evenement.preventDefault();
        for (const erreur of messages.values()) erreur.textContent = "";
        const donnees = Object.fromEntries(new FormData(formulaire));
        for (const {nom, choix, verrouille} of champs) {
            if (verrouille) donnees[nom] = valeurs[nom];
            if (choix) donnees[nom] = donnees[nom] ? Number(donnees[nom]) : null;
        }
        if (Object.hasOwn(donnees, "confirmationMotDePasse")) {
            if (donnees.motDePasseInitial !== donnees.confirmationMotDePasse) {
                messages.get("confirmationMotDePasse").textContent = "Les mots de passe doivent être identiques.";
                return;
            }
            delete donnees.confirmationMotDePasse;
        }
        valider.disabled = true;
        try { await enregistrer(donnees); }
        catch (erreur) {
            for (const [nom, texte] of Object.entries(erreur.champs ?? {})) {
                if (messages.has(nom)) messages.get(nom).textContent = texte;
            }
            signaler(erreur);
        } finally {
            for (const controle of formulaire.querySelectorAll("input[type=password]")) controle.value = "";
            valider.disabled = false;
        }
    });
    zone.append(lien("Retour", retour, "retour"), titre(titrePage), formulaire);
    return zone;
}
