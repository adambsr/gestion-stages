import {connecter, urlCsr} from "../api.js";

const formulaire = document.querySelector("#connexion");
const erreur = document.querySelector("#erreur");
const bouton = formulaire.querySelector("button");
const destinations = new Map([
    ["ADMIN", "admin/stages.html"],
    ["ENSEIGNANT", "enseignant.html"],
    ["ETUDIANT", "etudiant.html"]
]);

function afficherErreur(message) {
    erreur.textContent = message;
    erreur.hidden = false;
}

formulaire.addEventListener("submit", async evenement => {
    evenement.preventDefault();
    bouton.disabled = true;
    erreur.hidden = true;
    const {email, motDePasse} = Object.fromEntries(new FormData(formulaire));
    try {
        const {role} = await connecter({email, motDePasse});
        const destination = destinations.get(role);
        if (!destination) {
            afficherErreur("Ce compte ne donne pas accès à cette interface.");
            return;
        }
        window.location.replace(urlCsr(destination));
    } catch (exception) {
        afficherErreur(exception.code === "CSRF_INVALIDE"
            ? "Rechargez le formulaire ou soumettez-le à nouveau."
            : exception.status === 401 ? "Identifiants invalides." : "La connexion est indisponible.");
    } finally {
        formulaire.elements.motDePasse.value = "";
        bouton.disabled = false;
    }
});

bouton.disabled = false;
