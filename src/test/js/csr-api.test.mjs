import assert from "node:assert/strict";
import {readFile} from "node:fs/promises";
import test from "node:test";
import {chargerCsrf, connecter, deconnecter, lireStages, lireSuivi, modifierSuivi}
    from "../../main/resources/static/csr/js/api.js";

function json(objet, status = 200) {
    return Response.json(objet, {status});
}

test("la page statique de connexion fournit le formulaire et la zone d’erreur au client", async () => {
    const page = await readFile(new URL("../../main/resources/static/csr/connexion.html", import.meta.url), "utf8");
    assert.match(page, /<form\b[^>]*\bid="connexion"/);
    assert.match(page, /<p\b[^>]*\bid="erreur"[^>]*\bhidden\b/);
    assert.doesNotMatch(page, /\b(?:th|layout):[\w-]+=/);
});

test("enchaîne la connexion CSR, le suivi et la déconnexion sans exposer le JWT au script", async contexte => {
    const appels = [];
    const reponses = [
        json({headerName: "X-CSRF-TOKEN", token: "avant-connexion"}),
        json({role: "ENSEIGNANT"}),
        json({headerName: "X-CSRF-TOKEN", token: "apres-connexion"}),
        json([{id: 12}]),
        json({id: 12}),
        json({etat: "EN_COURS"}),
        json([{id: 31}]),
        json([]), json([]), json([]), json([]),
        json([{id: 71}]),
        json({code: "CONFLIT", message: "Version dépassée."}, 409),
        json({headerName: "X-CSRF-TOKEN", token: "jeton-renouvele"}),
        new Response(null, {status: 204})
    ];
    contexte.mock.method(globalThis, "fetch", async (url, options) => {
        appels.push({chemin: "/" + url.pathname.split("/api/")[1], ...options});
        assert.ok(reponses.length, "appel réseau inattendu");
        return reponses.shift();
    });

    assert.deepEqual(await connecter({email: "exemple@example.test", motDePasse: "fixture"}),
        {role: "ENSEIGNANT"});
    await chargerCsrf();
    assert.deepEqual(await lireStages(), [{id: 12}]);
    const suivi = await lireSuivi(12);
    assert.deepEqual(suivi.declarations, [[{id: 71}]]);
    await assert.rejects(modifierSuivi(12, "etapes/31/validation", "POST", {declarationId: 71}),
        erro => erro.status === 409 && erro.code === "CONFLIT");
    await chargerCsrf();
    await deconnecter();

    assert.deepEqual(appels.slice(0, 4).map(appel => appel.chemin), [
        "/auth/csr/csrf", "/auth/csr/login", "/auth/csr/csrf", "/stages"
    ]);
    assert.equal(appels[1].headers.get("X-CSRF-TOKEN"), "avant-connexion");
    assert.equal(appels[3].headers.has("X-CSRF-TOKEN"), false);
    const validations = appels.filter(appel => appel.chemin.endsWith("/validation"));
    assert.equal(validations.length, 1);
    assert.deepEqual(JSON.parse(validations[0].body), {declarationId: 71});
    assert.equal(validations[0].headers.get("X-CSRF-TOKEN"), "apres-connexion");
    assert.equal(appels.at(-1).headers.get("X-CSRF-TOKEN"), "jeton-renouvele");
    assert.ok(appels.every(appel => appel.credentials === "same-origin" && !appel.headers.has("Authorization")));
    assert.equal(reponses.length, 0);
});
