"""Recette HTTP d'Adam sur l'application demarree, avec la bibliotheque standard Python."""
import argparse
import http.cookiejar
import json
import os
import time
import urllib.error
import urllib.parse
import urllib.request
from html.parser import HTMLParser


class SansRedirection(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


class Formulaire(HTMLParser):
    def __init__(self):
        super().__init__()
        self.champs = {}

    def handle_starttag(self, tag, attrs):
        if tag == "input":
            attributs = dict(attrs)
            self.champs[attributs.get("name")] = attributs.get("value")


class Navigateur:
    def __init__(self, origine):
        self.origine = origine.rstrip("/")
        self.cookies = http.cookiejar.CookieJar()
        self.client = urllib.request.build_opener(
            SansRedirection(), urllib.request.HTTPCookieProcessor(self.cookies)
        )

    def appeler(self, chemin, methode="GET", donnees=None, headers=None):
        contenu = None if donnees is None else urllib.parse.urlencode(donnees).encode("utf-8")
        requete = urllib.request.Request(
            self.origine + chemin, data=contenu, method=methode, headers=headers or {}
        )
        try:
            reponse = self.client.open(requete, timeout=15)
        except urllib.error.HTTPError as erreur:
            reponse = erreur
        with reponse:
            return reponse.code, reponse.headers, reponse.read()

    def session_id(self):
        return next((c.value for c in self.cookies if c.name == "JSESSIONID"), None)

    def login(self, email, mot_de_passe, destination):
        status, headers, body = self.appeler("/login")
        assert status == 200, "GET /login"
        formulaire = Formulaire()
        formulaire.feed(body.decode("utf-8"))
        assert {"username", "password", "_csrf"} <= formulaire.champs.keys(), "Formulaire de connexion"
        jeton = formulaire.champs["_csrf"]
        assert jeton, "Jeton de connexion"
        ancien = self.session_id()
        assert ancien, "Session initiale"
        cookies = " ".join(headers.get_all("Set-Cookie", [])).lower()
        assert "httponly" in cookies and "samesite=lax" in cookies, "Attributs de cookie"
        status, headers, _ = self.appeler("/login", "POST", {
            "username": email, "password": mot_de_passe, "_csrf": jeton
        })
        assert status == 302 and headers["Location"].endswith(destination), "Redirection de connexion"
        assert self.session_id() and self.session_id() != ancien, "Renouvellement de session"
        return jeton

    def session(self, role, email):
        status, headers, body = self.appeler("/api/session")
        assert status == 200 and "no-store" in headers.get("Cache-Control", ""), "Session courante"
        reponse = json.loads(body)
        assert set(reponse) == {"id", "email", "role", "csrf"}, "Contrat SessionResponse"
        assert reponse["role"] == role and reponse["email"] == email, "Identite authentifiee"
        assert reponse["id"] > 0 and reponse["csrf"]["headerName"] == "X-CSRF-TOKEN"
        assert reponse["csrf"]["token"], "Jeton courant"
        return reponse["csrf"]["token"]


def erreur_json(reponse, status, code):
    obtenu, headers, body = reponse
    assert obtenu == status, "Statut HTTP attendu : " + str(status)
    assert "application/json" in headers.get("Content-Type", ""), "Format JSON"
    assert headers.get("Location") is None, "Absence de redirection API"
    erreur = json.loads(body)
    assert set(erreur) == {"status", "code", "message", "champs"}, "Enveloppe d'erreur"
    assert erreur["status"] == status and erreur["code"] == code and erreur["champs"] == {}, "Code d'erreur"


def recette(origine, demo, expiration):
    anonyme = Navigateur(origine)
    erreur_json(anonyme.appeler("/api/session"), 401, "NON_AUTHENTIFIE")
    erreur_json(anonyme.appeler("/api/stages/1/reunions", "POST"), 401, "NON_AUTHENTIFIE")
    assert anonyme.appeler("/admin")[0] == 302, "Redirection anonyme"
    comptes = [(os.environ["ADMIN_EMAIL"], os.environ["ADMIN_PASSWORD"], "ADMIN", "/admin/stages")]
    if demo:
        mdp = os.environ["DEMO_PASSWORD"]
        comptes += [
            ("enseignant.demo@example.test", mdp, "ENSEIGNANT", "/csr/enseignant.html"),
            ("etudiant.demo@example.test", mdp, "ETUDIANT", "/csr/etudiant.html"),
        ]
    for email, mot_de_passe, role, destination in comptes:
        navigateur = Navigateur(origine)
        ancien_jeton = navigateur.login(email, mot_de_passe, destination)
        jeton = navigateur.session(role, email)
        assert navigateur.appeler("/")[1]["Location"].endswith(destination), "Navigation par role"
        if role == "ADMIN":
            erreur_json(navigateur.appeler("/api/stages"), 403, "ACCES_INTERDIT")
        else:
            assert navigateur.appeler("/admin")[0] == 403, "Administration reservee"
        erreur_json(navigateur.appeler("/api/stages/1/reunions", "POST"), 403, "CSRF_INVALIDE")
        assert navigateur.appeler("/logout", "POST", {"_csrf": ancien_jeton})[0] == 403, "Ancien jeton refuse"
        assert navigateur.appeler("/logout")[0] == 403, "GET logout refuse"
        assert navigateur.appeler("/logout", "POST")[0] == 403, "Logout sans CSRF refuse"
        navigateur.session(role, email)
        status, headers, _ = navigateur.appeler("/logout", "POST", {"_csrf": jeton})
        assert status == 302 and headers["Location"].endswith("/login?logout"), "Logout"
        erreur_json(navigateur.appeler("/api/session"), 401, "NON_AUTHENTIFIE")
        print(role + " : connexion, cookie, autorisations, CSRF et logout verifies.", flush=True)

    if expiration:
        navigateur = Navigateur(origine)
        email, mot_de_passe, role, destination = comptes[0]
        navigateur.login(email, mot_de_passe, destination)
        navigateur.session(role, email)
        print("Attente de 65 secondes sur une instance configuree a 1 minute.", flush=True)
        time.sleep(65)
        erreur_json(navigateur.appeler("/api/session"), 401, "NON_AUTHENTIFIE")
        print("Expiration reelle de session verifiee.", flush=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--url", default="http://127.0.0.1:8080")
    parser.add_argument("--demo", action="store_true")
    parser.add_argument("--expiration", action="store_true")
    args = parser.parse_args()
    recette(args.url, args.demo, args.expiration)
