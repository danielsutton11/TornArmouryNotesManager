# Armoury Notes — self-hosted backend

A drop-in replacement for the third-party server behind the *Armoury Notes*
userscript. Spring Boot + Postgres, built to run on Railway. Your faction's data
lives entirely in **your** database.

## What it does differently from the original

- **You host it** — nothing leaves your Railway project. HTTPS is automatic.
- **Ownership categories** (`Faction Owned` / `Member owned` / `Loaned from`) with
  fixed colours, so the same category looks identical for everyone. Colour is
  decided **server-side** and can't be set inconsistently.
- **Filter/search** by owner or category (`GET /api/torn-notes/search`), plus a
  client-side filter bar.
- **Backend-only audit log** of every save/delete (who, when, before → after),
  visible only to leadership via `GET /api/audit`.
- **Reads gated to current faction members** — verified against the Torn API.

## API (all routes require both headers)

| Header | Meaning |
|---|---|
| `X-API-Key` | the shared **armoury key** (selects this faction's DB) |
| `X-Torn-API-Key` | the **caller's** public Torn API key (identifies them) |

`401` is returned **only** for a bad/missing armoury key. A non-member gets `200`
read-only on `access-check` but `403` on note data.

- `GET  /api/access-check` → `{role, canWrite, userId, name}`
- `GET  /api/torn-notes/{key}` · `PUT` · `DELETE`
- `POST /api/torn-notes/batch-get` `{keys:[…]}`
- `GET  /api/torn-notes/search?owner=&category=`
- `GET  /api/categories`
- `GET  /api/council` (leadership) · `POST /api/{leadership|council}/{add|remove}` `{userId}`
- `GET  /api/audit?itemKey=&actorId=&sinceHours=&limit=` (leadership)

## Deploy to Railway

1. **Push this project to a Git repo** and create a Railway project from it.
   Railway auto-detects Maven (Nixpacks): it runs `mvn -q package` then
   `java -jar target/*.jar`. No Dockerfile needed. `server.port` reads `PORT`.

2. **Add a Postgres plugin** to the project (New → Database → PostgreSQL).

3. **Set service variables** on the app service:

   ```
   SPRING_DATASOURCE_URL       = jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}
   SPRING_DATASOURCE_USERNAME  = ${{Postgres.PGUSER}}
   SPRING_DATASOURCE_PASSWORD  = ${{Postgres.PGPASSWORD}}

   ARMOURY_KEY                 = <a long random string — this is the shared key>
   FACTION_ID                  = <your faction's numeric id>
   REQUIRE_FACTION_MEMBERSHIP  = true
   ```

   `${{Postgres.*}}` are Railway's reference-variable syntax; they resolve to the
   Postgres plugin's values at deploy time.

4. **Deploy.** On first boot `ddl-auto: update` creates the `notes`, `access`
   and `audit` tables.

5. **Point the userscript** at your Railway URL (client patch, EDIT 1) and share
   the `ARMOURY_KEY` with the faction exactly as before.

## One-time bootstrap: seed the first leadership member

`/api/council` add/remove requires an existing leadership member, so seed
yourself directly in the DB once (Railway → Postgres → Query):

```sql
insert into access (torn_user_id, role, name, added_at)
values (1561637, 'LEADERSHIP', 'Dsuttz', now());
```

From then on you can manage council/leadership from the script's preferences
panel. Newly-added members show as name-less until they next load the script,
at which point their name is filled in automatically.

## Local run (optional)

With no datasource env vars set, it boots against an in-memory H2 database so you
can smoke-test without Postgres:

```
mvn spring-boot:run
# then, with ARMOURY_KEY set, hit http://localhost:8080/api/categories
```

## Notes / next steps

- Schema is managed by Hibernate `ddl-auto: update` for now. Once it settles,
  switch to Flyway + `validate` (same pattern as RooJuice) so migrations are
  explicit.
- Torn identity is cached ~5 min per key (`IDENTITY_CACHE_MINUTES`) to stay well
  under the 100-req/min-per-key Torn limit; each member uses their own key so
  load is naturally distributed.
- If `FACTION_ID` is left blank while `REQUIRE_FACTION_MEMBERSHIP=true`, the
  membership gate **fails open** (logs a warning) rather than locking everyone
  out. Flip that behaviour in `AuthInterceptor` if you'd rather fail closed.
