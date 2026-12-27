# ReCircle Backend

API for [ReCircle](https://github.com/jnuxvku/ReCircle), the recycling matching app for Da Nang.
Spring Boot 4.2, Java 21, Gradle, PostgreSQL (H2 for tests and quick starts).

## Run

Only Java 21 is needed. This uses an in-memory database that is empty after a restart:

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
| `ADMIN_PASSWORD` | empty | Opens the AI review screen, `/admin` and `/demo`. Empty = nobody can. Use a long one: `/demo/reset` deletes everything |
| `DEMO` | `true` | `POST /demo/samples` (adds sample posts) and `POST /demo/reset` (deletes all posts and records) |

## Deploy

`render.yaml` sets up the API and PostgreSQL on [Render](https://render.com): **New > Blueprint**, pick this repository, enter `ORS_API_KEY` and `ADMIN_PASSWORD`. A service that already exists does not ask: add `ADMIN_PASSWORD` under **Environment**. After that every push to `main` deploys.

Free plan: the API sleeps after 15 minutes without requests and takes a minute or more to wake up. The database is deleted after 30 days (plus 14 days to upgrade it).

Then set the repository variable `VITE_API_URL` in the frontend repository to the API's address and run its Pages workflow again.

## Before a public launch

- **Accounts are anonymous.** Each device gets one automatically, with a nickname. That protects addresses, but a banned user can come back with a new account, so verify at least the collectors.
- Nothing limits how many accounts or posts one visitor creates.
- `POST /demo/reset` deletes all posts and records. Set `DEMO=false` to remove it and `/demo/samples`.
- Tables are created by Hibernate (`ddl-auto: update`). Move to Flyway before changing the schema with real data in it.

## Sample values to replace

- CO₂e factors: `Material.java` (EPA WARM v16 table, Data team)
- Sorting rules: `src/main/resources/guide-items.json` (Data team)

See [docs/API.md](docs/API.md) for the API and [docs/design.md](docs/design.md) for the decisions behind it.
