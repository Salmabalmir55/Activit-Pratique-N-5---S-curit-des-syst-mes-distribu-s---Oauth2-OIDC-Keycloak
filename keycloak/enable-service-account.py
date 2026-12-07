"""Active les « Service accounts roles » du client ecom-client (grant client_credentials).

Keycloak 26.0.7 ne sait pas créer le compte de service pendant l'import du realm
(« Session not bound to a realm ») : on l'active donc par l'API d'administration, une fois Keycloak démarré.
Usage : python keycloak/enable-service-account.py
"""
import json
import urllib.parse
import urllib.request

KEYCLOAK = "http://localhost:8180"
REALM = "bdcc-realm"


def call(method, url, token=None, data=None, form=False):
    headers = {}
    body = None
    if data is not None:
        body = urllib.parse.urlencode(data).encode() if form else json.dumps(data).encode()
        headers["Content-Type"] = "application/x-www-form-urlencoded" if form else "application/json"
    if token:
        headers["Authorization"] = f"Bearer {token}"
    with urllib.request.urlopen(urllib.request.Request(url, data=body, headers=headers, method=method)) as r:
        raw = r.read()
        return json.loads(raw) if raw else None


admin = call("POST", f"{KEYCLOAK}/realms/master/protocol/openid-connect/token", data={
    "grant_type": "password", "client_id": "admin-cli", "username": "admin", "password": "admin"}, form=True)
token = admin["access_token"]
clients = call("GET", f"{KEYCLOAK}/admin/realms/{REALM}/clients?clientId=ecom-client", token)
client = clients[0]
client["serviceAccountsEnabled"] = True
call("PUT", f"{KEYCLOAK}/admin/realms/{REALM}/clients/{client['id']}", token, client)
print("Service accounts roles activés pour ecom-client")
