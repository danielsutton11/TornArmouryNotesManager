# Armoury Notes — self-hosted backend (multi-tenant)

A drop-in replacement for the third-party server behind the *Armoury Notes*
userscript. Spring Boot + Postgres on Railway. **One deployment serves every
faction in your family**, each fully isolated: a faction's notes, council/
leadership and audit log are private to that faction.

## How isolation works

Each faction has its own **armoury key**. The server maps that key → a *tenant*
(the faction) and scopes every read and write to it. Faction A's key can never
see faction B's data. Members don't need a special build of the script — they
just enter their own faction's armoury key in the userscript settings, exactly
as before.

Raw armoury keys are never stored — only their SHA-256 hashes.

## Roles & gating

- `role` ∈ `readonly | council | leadership`; `canWrite` = council or leadership.
- Reads are gated to **current members of that tenant's faction** (verified via
  the Torn API). Non-members authenticate but get no note data.
- `401` is returned **only** for an unrecognised armoury key (the client relies
  on this).

## API (per-faction; both headers required)

| Header | Meaning |
|---|---|
| `X-API-Key` | that faction's **armoury key** (selects the tenant) |
| `X-Torn-API-Key` | the **caller's** public Torn key (identifies them) |

- `GET  /api/access-check` → `{role, canWrite, userId, name}`
- `GET  /api/torn-notes/{key}` · `PUT` · `DELETE`
- `POST /api/torn-notes/batch-get` `{keys:[…]}`
- `GET  /api/torn-notes/search?owner=&category=`
- `GET  /api/categories`
- `GET  /api/council` (leadership) · `POST /api/{leadership|council}/{add|remove}` `{userId}`
- `GET  /api/audit?itemKey=&actorId=&sinceHours=&limit=` (leadership)

## Admin API (family administration)

Guarded by a single master key — header `X-Admin-Key: <ADMIN_KEY>`. Only you.

- `GET  /api/admin/tenants` → list factions (no keys)
- `POST /api/admin/tenants` `{name, factionId}` → **returns the armoury key once**
- `POST /api/admin/tenants/{id}/leaders` `{userId}` → appoint that faction's first leader
- `POST /api/admin/tenants/{id}/rotate-key` → new armoury key (once)
- `DELETE /api/admin/tenants/{id}` → remove a faction and all its data

## Deploy to Railway

1. Push this project to a Git repo; create a Railway project from it (Nixpacks
   auto-detects Maven → `mvn package` → `java -jar`).
2. Add a **PostgreSQL** plugin in the same project.
3. Set service variables on the app service:

   ```
   SPRING_DATASOURCE_URL       = jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}
   SPRING_DATASOURCE_USERNAME  = ${{Postgres.PGUSER}}
   SPRING_DATASOURCE_PASSWORD  = ${{Postgres.PGPASSWORD}}

   ADMIN_KEY                   = <a long random string — the master admin key>
   REQUIRE_FACTION_MEMBERSHIP  = true
   ```

   Note: there is **no** ARMOURY_KEY or FACTION_ID any more — those are now
   per-faction and created through the admin API.

4. Deploy. `ddl-auto: update` creates the `tenant`, `notes`, `access` and
   `audit` tables on first boot.

## Onboarding a faction (per faction)

With the app deployed and `ADMIN_KEY` set:

```bash
# 1. Create the faction — copy the armouryKey from the response (shown once)
curl -sX POST https://<app>.up.railway.app/api/admin/tenants \
  -H "X-Admin-Key: $ADMIN_KEY" -H "Content-Type: application/json" \
  -d '{"name":"Capacity X","factionId":<CAP_X_FACTION_ID>}'
# → {"id":1,"name":"Capacity X","factionId":...,"armouryKey":"<COPY THIS>"}

# 2. Appoint that faction's first leader (your Torn ID for Cap X)
curl -sX POST https://<app>.up.railway.app/api/admin/tenants/1/leaders \
  -H "X-Admin-Key: $ADMIN_KEY" -H "Content-Type: application/json" \
  -d '{"userId":1561637}'
```

Then hand that faction its `armouryKey`. The first leader manages the rest of
their council/leadership from the script's preferences panel. Repeat per faction.

## Local run (optional)

With no datasource env vars it boots on in-memory H2:

```
mvn spring-boot:run
```

## Notes

- Ownership categories are shared family-wide (edit them in `application.yml`).
- Torn identity is cached ~5 min per key to stay under the 100-req/min Torn limit.
- Schema is `ddl-auto: update` for now; switch to Flyway + `validate` once settled.
