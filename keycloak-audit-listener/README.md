# Keycloak Audit Event Listener (Task 3)

Custom Keycloak extension that logs security events and exposes a REST endpoint:

- **Events:** LOGIN / LOGIN_ERROR, LOGOUT, REGISTER / REGISTER_ERROR, UPDATE_PASSWORD / UPDATE_PASSWORD_ERROR
- **Format:** `[TIMESTAMP] [EVENT_TYPE] [USER_ID] [USERNAME] [IP_ADDRESS] [DETAILS]`
- **Levels:** INFO (success only), WARN (success + failures), DEBUG (all)
- **Rotation:** daily file `audit-YYYY-MM-DD.log`
- **REST:** `GET /realms/{realm}/audit-logs/latest` → last 100 lines (admin-only)
- **Webhook:** failed logins sent to external URL with `X-Signature` HMAC

---

## 1) Build

Requires **JDK 17** and Maven.

```bash
mvn -q -DskipTests clean package
keycloak-audit-listener/target/keycloak-audit-listener-1.0.0.jar
```

## 2) Start Keycloak and mount the provider jar

```bash
mkdir -p keycloak-providers keycloak-data
cp keycloak-audit-listener/target/keycloak-audit-listener-1.0.0.jar keycloak-providers/
docker compose up -d --force-recreate
```
ensure log dir exists (inside container)
```bash
docker compose exec keycloak bash -lc 'mkdir -p /opt/keycloak/data/log/audit && chown -R keycloak:keycloak /opt/keycloak/data/log'
````
## 4) Enable the listener

In the Admin Console (http://localhost:8180/ → log in with admin/admin):

Realm: choose `master` (or create your own realm and substitute REALM below)

Realm settings → Events → Event listeners: add audit-listener → Save

## 5) Generate test events
Set the realm you’re testing:
```bash
export REALM=master
```
Failed login (LOGIN_ERROR)
```bash
curl -s -i \
  -X POST "http://localhost:8180/realms/$REALM/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=admin-cli&username=admin&password=WRONGPASS"
```
Successful login (LOGIN)
```bash
curl -s -X POST "http://localhost:8180/realms/$REALM/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=admin-cli&username=admin&password=admin" | jq .
```
## 6) verify logs
```bash
docker compose exec keycloak bash -lc \
'ls -l /opt/keycloak/data/log/audit/ && tail -n 50 /opt/keycloak/data/log/audit/audit-$(date +%F).log'
```
## 7) Test REST endpoint
Get an admin token and call the endpoint
```bash
ADM=$(curl -s -X POST "http://localhost:8180/realms/master/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=admin-cli&username=admin&password=admin&grant_type=password" | jq -r .access_token)
```
```bash
curl -s "http://localhost:8180/realms/$REALM/audit-logs/latest" \
  -H "Authorization: Bearer $ADM" | jq 
```
Expected: JSON array of log lines.
P.S. - If you get 403, assign user admin the realm-management client role realm-admin (or view-events) in Users → admin → Role mappings.


