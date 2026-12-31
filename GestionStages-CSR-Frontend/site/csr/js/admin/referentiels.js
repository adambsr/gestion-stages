import {element, lien, tableau} from "../commun.js";
import {action, afficherMessage, apiAdmin, compteur, editeur, titre} from "./interface.js";

const champ = (nom, label, max, type = "text", requis = true) => ({nom, label, max, type, requis});
const nom = champ("nom", "Nom", 80);
const prenom = champ("prenom", "Prénom", 80);
const email = champ("email", "E-mail", 150, "email");
const nomComplet = item => `${item.prenom} ${item.nom}`;
const motsDePasse = [
    {...champ("motDePasseInitial", "Mot de passe initial", 72, "password"), min: 8},
    {...champ("confirmationMotDePasse", "Confirmation du mot de passe", 72, "password"), min: 8}
];

const definitions = {
    etudiants: {
        titre: "Liste des étudiants", ajout: "Ajouter un étudiant", modification: "Modifier un étudiant",
        type: "étudiant", vide: "Aucun étudiant enregistré.", nom: nomComplet, compte: true,
        champs: [champ("matricule", "Matricule", 30), nom, prenom, email, champ("classe", "Classe", 50)],
        colonnes: ["Étudiant", "E-mail", "Classe", "Compte"],
        valeurs: item => [identite(nomComplet(item), item.matricule), element("span", "coupable", item.email),
            item.classe, etatCompte(item)]
    },
    enseignants: {
        titre: "Liste des enseignants", ajout: "Ajouter un enseignant", modification: "Modifier un enseignant",
        type: "enseignant", vide: "Aucun enseignant enregistré.", nom: nomComplet, compte: true,
        champs: [nom, prenom, email, champ("specialite", "Spécialité", 100)],
        colonnes: ["Enseignant", "E-mail", "Spécialité", "Compte"],
        valeurs: item => [identite(nomComplet(item)), element("span", "coupable", item.email),
            item.specialite, etatCompte(item)]
    },
    entreprises: {
        titre: "Liste des entreprises", ajout: "Ajouter une entreprise", modification: "Modifier une entreprise",
        type: "entreprise", vide: "Aucune entreprise enregistrée.", nom: item => item.raisonSociale, compte: false,
        champs: [champ("raisonSociale", "Raison sociale", 150), champ("adresse", "Adresse", 250, "text", false),
            {...email, requis: false}, champ("telephone", "Téléphone", 30, "tel", false)],
        colonnes: ["Entreprise", "E-mail", "Téléphone"],
        valeurs: item => [identite(item.raisonSociale, item.adresse),
            element("span", "coupable", item.email ?? "Non renseigné"), item.telephone ?? "Non renseigné"]
    }
};

function etatCompte(item) {
    return element("span", `etat compte-${item.actif ? "actif" : "inactif"}`, item.actif ? "Actif" : "Inactif");
}

function identite(nom, detail) {
    const bloc = element("div");
    bloc.append(element("span", "principal", nom));
    if (detail) bloc.append(element("span", "secondaire", detail));
    return bloc;
}

export async function afficherReferentiel(rubrique, vue, id, rafraichir) {
    const definition = definitions[rubrique];
    const page = `${rubrique}.html`;
    if (vue === "nouveau" || vue === "modifier") {
        const creation = vue === "nouveau";
        const route = creation ? rubrique : `${rubrique}/${id}`;
        const valeurs = creation ? {} : await apiAdmin(route);
        const champs = creation && definition.compte ? [...definition.champs, ...motsDePasse] : definition.champs;
        return [editeur({
            titrePage: creation ? definition.ajout : definition.modification, champs, valeurs, retour: page,
            enregistrer: async donnees => {
                await apiAdmin(route, {methode: creation ? "POST" : "PUT", donnees});
                window.location.assign(`${page}?enregistre`);
            }
        })];
    }

    const items = await apiAdmin(rubrique);
    const lignes = items.map(item => {
        const actions = element("div", "boutons");
        const modifier = lien("Modifier", `?vue=modifier&id=${item.id}`, "btn btn-default btn-sm");
        modifier.setAttribute("aria-label", `Modifier ${definition.nom(item)}`);
        actions.append(modifier);
        if (definition.compte) {
            actions.append(action(item.actif ? "Désactiver" : "Activer", "btn btn-default btn-sm", async () => {
                await apiAdmin(`comptes/${item.compteId}/activation`, {methode: "PUT", donnees: {actif: !item.actif}});
                await rafraichir();
                afficherMessage("Compte mis à jour.");
            }, item.actif ? "Désactiver ce compte ?" : undefined));
        }
        actions.append(action("Supprimer", "btn btn-danger btn-sm", async () => {
            await apiAdmin(`${rubrique}/${item.id}`, {methode: "DELETE"});
            await rafraichir();
            afficherMessage("Fiche supprimée.");
        }, "Confirmer la suppression ?"));
        return [...definition.valeurs(item), actions];
    });
    return [titre(definition.titre, compteur(items.length, definition.type),
        lien(definition.ajout, "?vue=nouveau", "btn btn-primary actions")),
        tableau([...definition.colonnes, "Actions"], lignes, definition.vide)];
}
