"""Teste les trois grants du realm bdcc-realm (comme avec curl) et analyse le contenu des JWT.

Usage : python keycloak/test-grants.py
"""
import base64
import json
import urllib.parse
import urllib.request

TOKEN_URL = "http://localhost:8180/realms/bdcc-realm/protocol/openid-connect/token"
CLIENT = {"client_id": "ecom-client", "client_secret": "ecom-client-secret"}


def post(data):
    body = urllib.parse.urlencode({**CLIENT, **data}).encode()
    with urllib.request.urlopen(urllib.request.Request(TOKEN_URL, data=body), timeout=30) as response:
        return json.load(response)


def claims(jwt):
    payload = jwt.split(".")[1]
    payload += "=" * (-len(payload) % 4)
    return json.loads(base64.urlsafe_b64decode(payload))


def show(title, token_response):
    access = claims(token_response["access_token"])
    print(f"== {title}")
    print("  champs de la réponse :", ", ".join(sorted(token_response)))
    print("  access_token  : utilisateur =", access.get("preferred_username"),
          "| rôles =", access.get("realm_access", {}).get("roles"),
          "| azp =", access.get("azp"), "| expire dans", token_response["expires_in"], "s")
    if "refresh_token" in token_response:
        refresh = claims(token_response["refresh_token"])
        print("  refresh_token : typ =", refresh.get("typ"), "| expire dans", token_response["refresh_expires_in"], "s")


for username in ("user1", "admin1"):
    first = post({"grant_type": "password", "username": username, "password": "1234"})
    show(f"grant password ({username})", first)
    show(f"grant refresh_token ({username})", post({"grant_type": "refresh_token",
                                                    "refresh_token": first["refresh_token"]}))
show("grant client_credentials", post({"grant_type": "client_credentials"}))
