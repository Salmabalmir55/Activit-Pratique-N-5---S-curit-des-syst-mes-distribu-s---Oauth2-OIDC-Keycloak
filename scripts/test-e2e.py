"""Vérification de bout en bout : Keycloak, Inventory Service et Order Service lancés.

Pour chaque utilisateur, un jeton est demandé à Keycloak puis les API sont appelées avec ce jeton.
Le résultat est écrit dans docs/e2e-result.json.
Usage : python scripts/test-e2e.py
"""
import json
import pathlib
import urllib.error
import urllib.parse
import urllib.request

KEYCLOAK = "http://localhost:8180/realms/bdcc-realm/protocol/openid-connect/token"
INVENTORY = "http://localhost:8087"
ORDER = "http://localhost:8088"


def token(username):
    data = urllib.parse.urlencode({"grant_type": "password", "client_id": "ecom-client",
                                   "client_secret": "ecom-client-secret", "username": username,
                                   "password": "1234"}).encode()
    with urllib.request.urlopen(urllib.request.Request(KEYCLOAK, data=data), timeout=30) as response:
        return json.load(response)["access_token"]


def status(url, jwt=None):
    request = urllib.request.Request(url, headers={"Authorization": f"Bearer {jwt}"} if jwt else {})
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            return response.status
    except urllib.error.HTTPError as error:
        return error.code


tokens = {"user1": token("user1"), "admin1": token("admin1")}
CHECKS = [
    # (utilisateur, URL, statut attendu, signification)
    (None, INVENTORY + "/api/products", 401, "sans jeton : refusé"),
    (None, ORDER + "/api/orders", 401, "sans jeton : refusé"),
    ("user1", INVENTORY + "/api/products", 403, "USER ne peut pas lister les produits (ADMIN requis)"),
    ("user1", INVENTORY + "/api/products/P01", 200, "USER peut consulter un produit"),
    ("user1", ORDER + "/api/orders", 200, "USER liste les commandes (Order appelle Inventory avec le même JWT)"),
    ("admin1", INVENTORY + "/api/products", 200, "ADMIN liste les produits"),
    ("admin1", ORDER + "/api/orders", 200, "ADMIN (qui a aussi USER) liste les commandes"),
]
results = []
for user, url, expected, meaning in CHECKS:
    got = status(url, tokens.get(user))
    results.append({"utilisateur": user or "anonyme", "url": url, "attendu": expected, "obtenu": got,
                    "ok": got == expected, "signification": meaning})
    print(("OK    " if got == expected else "ECHEC ") + f"{user or 'anonyme':7} GET {url.split('localhost')[1]:20} "
          f"-> {got} ({meaning})")

output = pathlib.Path(__file__).resolve().parent.parent / "docs" / "e2e-result.json"
output.parent.mkdir(exist_ok=True)
output.write_text(json.dumps(results, ensure_ascii=False, indent=2), encoding="utf-8")
print(f"{sum(r['ok'] for r in results)}/{len(results)} vérifications réussies -> {output}")
raise SystemExit(0 if all(r["ok"] for r in results) else 1)
