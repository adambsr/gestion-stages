"""Recette HTTP destructive réservée au projet Compose Jalon 7 isolé.

Usage: python scripts/recette-jalon7.py --env-file .env.jalon7
Le script refuse tout autre port que celui du fichier privé et les ports habituels.
"""

import argparse
import http.cookiejar
import json
import re
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path


def configurer(fichier):
    valeurs = {}
    for ligne in Path(fichier).read_text(encoding="utf-8").splitlines():
        if ligne and not ligne.startswith("#"):
            nom, valeur = ligne.split("=", 1)
            valeurs[nom] = valeur
    if valeurs.get("DB_NAME") != "gestion_stages_j7" or valeurs.get("APP_PORT") != "18082":
        raise SystemExit("Recette refusée : base ou port isolé inattendu.")
    return valeurs


class Client:
    def __init__(self, base):
        self.base = base
        self.cookies = http.cookiejar.CookieJar()
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.cookies))
        self.csrf = None

    def appel(self, chemin, methode="GET", donnees=None, attendu=200, csrf=True, formulaire=False):
        corps = None
        entetes = {"Accept": "application/json" if chemin.startswith("/api/") else "text/html"}
        if donnees is not None:
            if formulaire:
                corps = urllib.parse.urlencode(donnees).encode()
                entetes["Content-Type"] = "application/x-www-form-urlencoded"
            else:
                corps = json.dumps(donnees).encode()
                entetes["Content-Type"] = "application/json"
        if csrf and methode in ("POST", "PUT", "DELETE") and self.csrf:
            entetes[self.csrf["headerName"]] = self.csrf["token"]
        requete = urllib.request.Request(self.base + chemin, data=corps, headers=entetes, method=methode)
        try:
            with self.opener.open(requete, timeout=20) as reponse:
                code, contenu = reponse.status, reponse.read()
        except urllib.error.HTTPError as erreur:
            code, contenu = erreur.code, erreur.read()
        if code != attendu:
            detail = ""
            try:
                detail = json.loads(contenu).get("code", "")
            except (ValueError, AttributeError):
                pass
            raise AssertionError(f"{methode} {chemin}: attendu {attendu}, obtenu {code} {detail}")
        if not contenu:
            return None
        if chemin.startswith("/api/"):
            return json.loads(contenu)
        return contenu.decode("utf-8")

    def ouvrir_csr(self, email, mot_de_passe):
        sessions_avant = [(c.name, c.value) for c in self.cookies if c.name == "JSESSIONID"]
        self.csrf = self.appel("/api/auth/csr/csrf")
        role = self.appel("/api/auth/csr/login", "POST", {"email": email, "motDePasse": mot_de_passe})["role"]
        self.csrf = self.appel("/api/auth/csr/csrf")
        assert sessions_avant == [(c.name, c.value) for c in self.cookies if c.name == "JSESSIONID"]
        return role


def verifier():
    parser = argparse.ArgumentParser()
    parser.add_argument("--env-file", required=True)
    parser.add_argument("--verify-stage", type=int)
    parser.add_argument("--marker")
    parser.add_argument("--save-revoked", action="store_true")
    parser.add_argument("--verify-revoked", action="store_true")
    args = parser.parse_args()
    valeurs = configurer(args.env_file)
    base = "http://127.0.0.1:" + valeurs["APP_PORT"]
    revoked_file = Path(args.env_file).with_name(".env.jalon7-revoked")
    if args.verify_revoked:
        jeton = revoked_file.read_text(encoding="utf-8").strip()
        assert jeton and "\n" not in jeton
        requete = urllib.request.Request(base + "/api/admin/statistiques", headers={
            "Accept": "application/json", "Cookie": "GESTION_STAGES_CSR=" + jeton})
        try:
            urllib.request.urlopen(requete, timeout=20)
        except urllib.error.HTTPError as erreur:
            assert erreur.code == 401, f"Jeton révoqué : attendu 401, obtenu {erreur.code}"
        else:
            raise AssertionError("Jeton révoqué accepté")
        print("JWT révoqué refusé après redémarrage.")
        return
    admin = Client(base)
    assert Client(base).appel("/api/admin/statistiques", attendu=401)["code"] == "NON_AUTHENTIFIE"
    assert admin.ouvrir_csr(valeurs["ADMIN_EMAIL"], valeurs["ADMIN_PASSWORD"]) == "ADMIN"
    assert "Connexion" in admin.appel("/admin/stages")
    assert admin.appel("/api/admin/entreprises", "POST", {
        "raisonSociale": "Invalide", "role": "ADMIN"}, 400)["code"] == "VALIDATION"
    if args.verify_stage is not None:
        assert args.marker and re.fullmatch(r"[0-9a-f]{8}", args.marker)
        stage = admin.appel("/api/admin/stages/" + str(args.verify_stage))
        assert stage["etat"] == "TERMINE" and args.marker in stage["sujet"]
        assert len(admin.appel("/api/admin/stages/" + str(args.verify_stage) + "/historique")) > 5
        assert admin.appel("/api/admin/statistiques")["termines"] >= 1
        print("Persistance HTTP vérifiée : stage terminé, historique et statistiques conservés.")
        return
    nonce = __import__("secrets").token_hex(4)
    passe = valeurs["RECETTE_PASSWORD"]
    enseignants = []
    etudiants = []
    for i in (1, 2):
        enseignants.append(admin.appel("/api/admin/enseignants", "POST", {
            "nom": f"Recette{nonce}", "prenom": f"Prof{i}",
            "email": f"prof{i}-{nonce}@example.test", "specialite": "Informatique",
            "motDePasseInitial": passe}, 201))
        etudiants.append(admin.appel("/api/admin/etudiants", "POST", {
            "matricule": f"J7{nonce.upper()}{i}", "nom": f"Recette{nonce}", "prenom": f"Eleve{i}",
            "email": f"eleve{i}-{nonce}@example.test", "classe": "IIT",
            "motDePasseInitial": passe}, 201))
    entreprise = admin.appel("/api/admin/entreprises", "POST", {
        "raisonSociale": f"Entreprise recette {nonce}"}, 201)
    entreprise = admin.appel("/api/admin/entreprises/" + str(entreprise["id"]), "PUT", {
        "raisonSociale": f"Entreprise recette {nonce}", "adresse": "Adresse vérifiée",
        "email": None, "telephone": None})
    assert entreprise["adresse"] == "Adresse vérifiée"
    provisoire = admin.appel("/api/admin/entreprises", "POST", {
        "raisonSociale": f"Entreprise provisoire {nonce}"}, 201)
    admin.appel("/api/admin/entreprises/" + str(provisoire["id"]), "DELETE", attendu=204)
    admin.appel("/api/admin/entreprises/" + str(provisoire["id"]), attendu=404)
    stages = []
    for i in (0, 1):
        stage = admin.appel("/api/admin/stages", "POST", {
            "etudiantId": etudiants[i]["id"], "entrepriseId": entreprise["id"],
            "sujet": f"Stage recette {nonce} {i+1}", "dateDebut": "2027-02-01",
            "dateFin": "2027-05-31"}, 201)
        assert stage["etat"] == "PLANIFIE" and stage["nombreEtapes"] == 3
        stages.append(stage)
    chemin = "/api/admin/stages/" + str(stages[0]["id"])
    admin.appel(chemin + "/demarrage", "POST", attendu=409)
    admin.appel(chemin + "/affectation", "PUT", {"enseignantId": enseignants[0]["id"]})
    admin.appel(chemin + "/demarrage", "POST")
    assert admin.appel(chemin)["etat"] == "EN_COURS"

    ssr = Client(base)
    page = ssr.appel("/login")
    jeton = re.search(r'name="_csrf"[^>]*value="([^"]+)"', page)
    assert jeton, "Jeton CSRF SSR absent"
    ssr.appel("/login", "POST", {"username": valeurs["ADMIN_EMAIL"],
        "password": valeurs["ADMIN_PASSWORD"], "_csrf": jeton.group(1)}, formulaire=True)
    assert "Stage recette " + nonce in ssr.appel("/admin/stages")
    assert ssr.appel("/admin/stages/" + str(stages[0]["id"]))
    assert ssr.appel("/api/admin/statistiques", attendu=401)["code"] == "NON_AUTHENTIFIE"

    eleve = Client(base)
    prof = Client(base)
    assert eleve.ouvrir_csr(etudiants[0]["email"], passe) == "ETUDIANT"
    assert prof.ouvrir_csr(enseignants[0]["email"], passe) == "ENSEIGNANT"
    suivi = "/api/stages/" + str(stages[0]["id"])
    assert len(eleve.appel("/api/stages")) == 1
    assert len(prof.appel("/api/stages")) == 1
    assert eleve.appel("/api/admin/statistiques", attendu=403)["code"] == "ACCES_INTERDIT"
    etapes = eleve.appel(suivi + "/etapes")
    premiere = suivi + "/etapes/" + str(etapes[0]["id"])
    assert eleve.appel(premiere + "/avancements", "POST", {
        "description": "Sans CSRF"}, 403, csrf=False)["code"] == "CSRF_INVALIDE"
    assert eleve.appel(premiere + "/avancements") == []
    ancienne = eleve.appel(premiere + "/avancements", "POST", {"description": "Version initiale"}, 201)
    nouvelle = eleve.appel(premiere + "/avancements", "POST", {"description": "Version révisée"}, 201)
    assert len(eleve.appel(premiere + "/avancements")) == 2
    prof.appel(premiere + "/validation", "POST", {"declarationId": ancienne["id"]}, 409)
    eleve.appel(suivi + "/livrables", "POST", {"titre": "Rapport", "description": "Version un", "lien": None}, 201)
    prof.appel(suivi + "/reunions", "POST", {"dateHeure": "2027-03-12T10:30:00", "objet": "Suivi", "compteRendu": None}, 201)
    for type_retour in ("OBSERVATION", "RECOMMANDATION"):
        prof.appel(suivi + "/observations", "POST", {"type": type_retour, "contenu": "Retour de recette"}, 201)
    assert len(eleve.appel(suivi + "/observations")) == 2
    prof.appel(premiere + "/validation", "POST", {"declarationId": nouvelle["id"]})
    admin.appel(chemin + "/affectation", "PUT", {"enseignantId": enseignants[1]["id"]})
    prof.appel(suivi, attendu=403)
    nouveau_prof = Client(base)
    assert nouveau_prof.ouvrir_csr(enseignants[1]["email"], passe) == "ENSEIGNANT"
    assert nouveau_prof.appel(suivi)["id"] == stages[0]["id"]
    for etape in etapes[1:]:
        route = suivi + "/etapes/" + str(etape["id"])
        declaration = eleve.appel(route + "/avancements", "POST", {"description": "Étape terminée"}, 201)
        nouveau_prof.appel(route + "/validation", "POST", {"declarationId": declaration["id"]})
    assert admin.appel(chemin)["etat"] == "TERMINE"
    assert "Stage recette " + nonce in ssr.appel("/admin/stages")
    assert len(admin.appel(chemin + "/historique")) > 5
    assert admin.appel("/api/admin/statistiques")["termines"] >= 1
    stats = admin.appel("/api/admin/statistiques")
    page_stats = ssr.appel("/admin/statistiques")
    for cle in ("total", "planifies", "enCours", "termines", "affectes", "sansEncadrant"):
        assert f'id="{cle}">{stats[cle]}<' in page_stats
    eleve.appel(premiere + "/avancements", "POST", {"description": "Trop tard"}, 409)
    assert len(eleve.appel("/api/stages")) == 1

    # Les deux cookies dans un même navigateur restent indépendants.
    ensemble = Client(base)
    page = ensemble.appel("/login")
    jeton = re.search(r'name="_csrf"[^>]*value="([^"]+)"', page)
    ensemble.appel("/login", "POST", {"username": valeurs["ADMIN_EMAIL"],
        "password": valeurs["ADMIN_PASSWORD"], "_csrf": jeton.group(1)}, formulaire=True)
    ensemble.ouvrir_csr(valeurs["ADMIN_EMAIL"], valeurs["ADMIN_PASSWORD"])
    assert any(c.name == "JSESSIONID" for c in ensemble.cookies)
    jeton_revoque = next(c.value for c in ensemble.cookies if c.name == "GESTION_STAGES_CSR")
    ensemble.appel("/api/auth/csr/logout", "POST", attendu=204)
    if args.save_revoked:
        revoked_file.write_text(jeton_revoque + "\n", encoding="utf-8")
    ensemble.appel("/api/admin/statistiques", attendu=401)
    assert "Stage recette " + nonce in ensemble.appel("/admin/stages")
    ensemble.ouvrir_csr(valeurs["ADMIN_EMAIL"], valeurs["ADMIN_PASSWORD"])
    page = ensemble.appel("/login")
    jeton = re.search(r'name="_csrf"[^>]*value="([^"]+)"', page)
    ensemble.appel("/logout", "POST", {"_csrf": jeton.group(1)}, formulaire=True, csrf=False)
    assert "Connexion" in ensemble.appel("/admin/stages")
    assert ensemble.appel("/api/admin/statistiques")["termines"] >= 1
    print("Recette Jalon 7 réussie : parité, trois rôles, versions, droits, clôture et logout indépendant.")
    print(f"Marqueur de recette : {nonce}; stage terminé : {stages[0]['id']}")


if __name__ == "__main__":
    verifier()
