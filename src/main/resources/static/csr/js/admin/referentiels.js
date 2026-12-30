import {element, lien, tableau} from "../commun.js";
import {action, afficherMessage, apiAdmin, editeur, titre} from "./interface.js";

const champ = (nom, label, max, type = "text", requis = true) => ({nom, label, max, type, requis});
const nom = champ("nom", "Nom", 80);
const prenom = champ("prenom", "Prénom", 80);
const email = champ("email", "E-mail", 150, "email");
const motsDePasse = [
    {...champ("motDePasseInitial", "Mot de passe initial", 72, "password"), min: 8},
    {...champ("confirmationMotDePasse", "Confirmation du mot de passe", 72, "password"), min: 8}
];

const definitions = {
    etudiants: {
        titre: "Étudiants", ajout: "Ajouter un étudiant", compte: true,
        champs: [champ("matricule", "Matricule", 30), nom, prenom, email, champ("classe", "Classe", 50)],
        colonnes: ["Matricule", "Nom et prénom", "E-mail", "Classe", "Compte"],
        valeurs: item => [item.matricule, `${item.nom} ${item.prenom}`, item.email, item.classe, etatCompte(item)]
    },
    enseignants: {
        titre: "Enseignants", ajout: "Ajouter un enseignant", compte: true,
        champs: [nom, prenom, email, champ("specialite", "Spécialité", 100)],
        colonnes: ["Nom et prénom", "E-mail", "Spécialité", "Compte"],
        valeurs: item => [`${item.nom} ${item.prenom}`, item.email, item.specialite, etatCompte(item)]
    },
    entreprises: {
        titre: "Entreprises", ajout: "Ajouter une entreprise", compte: false,
        champs: [champ("raisonSociale", "Raison sociale", 150), champ("adresse", "Adresse", 250, "text", false),
            {...email, requis: false}, champ("telephone", "Téléphone", 30, "tel", false)],
        colonnes: ["Raison sociale", "Adresse", "E-mail", "Téléphone"],
        valeurs: item => [item.raisonSociale, item.adresse ?? "—", item.email ?? "—", item.telephone ?? "—"]
    }
};

function etatCompte(item) {
    return element("span", `etat etat-${item.actif ? "TERMINE" : "PLANIFIE"}`, item.actif ? "Actif" : "Inactif");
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
            titrePage: creation ? definition.ajout : "Modifier la fiche", champs, valeurs, retour: page,
            enregistrer: async donnees => {
                await apiAdmin(route, {methode: creation ? "POST" : "PUT", donnees});
                window.location.assign(`${page}?enregistre`);
            }
        })];
    }

    const items = await apiAdmin(rubrique);
    const lignes = items.map(item => {
        const actions = element("div", "boutons");
        actions.append(lien("Modifier", `?vue=modifier&id=${item.id}`, "btn btn-default btn-sm"));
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
    return [titre(definition.titre, element("span", "compteur", items.length),
        lien(definition.ajout, "?vue=nouveau", "btn btn-primary actions")),
        tableau([...definition.colonnes, "Actions"], lignes, "Aucune fiche enregistrée.")];
}
