# ReCircle Backend

API for [ReCircle](https://github.com/jnuxvku/ReCircle), the recycling matching app for Da Nang.
Spring Boot 4.2, Java 21, Gradle, PostgreSQL (H2 for tests and quick starts).

## Run

Only Java 21 is needed. This uses an in-memory database that is empty after a restart, then filled with sample data:

```bash
./gradlew bootRun
```

With PostgreSQL, so data is kept (needs Docker):

```bash
docker compose up -d
SPRING_PROFILES_ACTIVE=postgres ./gradlew bootRun
```

Then, in the frontend repository, put `VITE_API_URL=http://localhost:8080` in `.env.local` and run `npm run dev`.

Tests: `./gradlew test`

## Settings

Set these as environment variables, or in a `.env` file in this folder (one `NAME=value` per line, ignored by Git).

| Variable | Default | Meaning |
|---|---|---|
| `PORT` | `8080` | |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, or `DB_URL`; `DB_USER`, `DB_PASSWORD` | local compose values | Used with the `postgres` profile |
| `CORS_ORIGINS` | local Vite ports and GitHub Pages | Web origins that may call the API |
| `AI_SERVER_URL` | empty | Classification server. Empty = sample results |
| `ORS_API_KEY` | empty | [openrouteservice](https://account.heigit.org) key for routes, and for place search when Photon is down. Empty = the public OSRM demo server for routes, which is for light use only |
| `DEMO` | `true` | Sample data and `POST /demo/reset` |

## Deploy

`render.yaml` sets up the API and PostgreSQL on [Render](https://render.com): **New > Blueprint**, pick this repository, enter `ORS_API_KEY`. After that every push to `main` deploys.

Free plan: the API sleeps after 15 minutes without requests and takes a minute or more to wake up. The database is deleted after 30 days (plus 14 days to upgrade it).

Then set the repository variable `VITE_API_URL` in the frontend repository to the API's address and run its Pages workflow again.

## Before a public launch

- **There is no login.** `X-Role` picks one of two shared accounts, so anyone can act as either. Replace `CallerResolver` once the login method is decided.
- `/admin/reviews` is open to everyone for the same reason.
- `POST /demo/reset` deletes all data. Set `DEMO=false` to remove it. That also stops creating the demo accounts, so the API needs real accounts by then.
- Tables are created by Hibernate (`ddl-auto: update`). Move to Flyway before changing the schema with real data in it.

## Sample values to replace

- CO₂e factors: `Material.java` (EPA WARM v16 table, Data team)
- Sorting rules: `src/main/resources/guide-items.json` (Data team)
- Earlier history on the impact and review screens: `ImpactController`, `ReviewController`

See [docs/API.md](docs/API.md) for the API and [docs/design.md](docs/design.md) for the decisions behind it.
