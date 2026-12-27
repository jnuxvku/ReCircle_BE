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
| `AI_SERVER_URL` | empty | A separate classification server. Empty = the built-in model |
| `ORS_API_KEY` | empty | [openrouteservice](https://account.heigit.org) key for routes, and for place search when Photon is down. Empty = the public OSRM demo server for routes, which is for light use only |
| `ADMIN_PASSWORD` | empty | Opens the AI review screen, `/admin` and `/demo`. Empty = nobody can. Use a long one: `/demo/reset` deletes everything |
| `DEMO` | `true` | `POST /demo/samples` (adds sample posts) and `POST /demo/reset` (deletes all posts and records) |

## Deploy

`render.yaml` sets up the API and PostgreSQL on [Render](https://render.com): **New > Blueprint**, pick this repository, enter `ORS_API_KEY` and `ADMIN_PASSWORD`. A service that already exists does not ask: add `ADMIN_PASSWORD` under **Environment**.

Every push to `main` runs the tests on GitHub Actions and, if they pass, deploys to Render (`.github/workflows/ci.yml`). This needs the repository secret `RENDER_DEPLOY_HOOK_URL`: copy it from the service's **Settings > Deploy Hook** on Render. Anyone with that address can start a deploy, so keep it secret.

Free plan: the API sleeps after 15 minutes without requests and takes a minute or more to wake up. The database is deleted after 30 days (plus 14 days to upgrade it).

Then set the repository variable `VITE_API_URL` in the frontend repository to the API's address and run its Pages workflow again.

## Photo classification

`src/main/resources/ai/garbage265.onnx` runs inside this server (ONNX Runtime, about 300 MB of memory for everything). It is a YOLOv5s classifier with 265 classes, trained by the team for [ReCircle_AI](https://github.com/jnuxvku/ReCircle_AI); its training log records 75% top-1 accuracy. Photos sent to it are not stored.

- Under 60% certainty, or with 20% or more suspicion of something hazardous, the app asks the user to choose.
- To use a newer model, replace the file. With other classes, also update `ai/items.csv` and `CLASSES` in `PhotoClassifier`.
- It cannot tell weight or count: `items.csv` holds a typical weight for one item.

Credits: training code and class list from [lizuju/garbage265](https://github.com/lizuju/garbage265) (MIT) and [YOLOv5](https://github.com/ultralytics/yolov5) (GPL-3.0 for the version used).

## Before a public launch

- **Accounts are anonymous.** Each device gets one automatically, with a nickname. That protects addresses, but a banned user can come back with a new account, so verify at least the collectors.
- Nothing limits how many accounts or posts one visitor creates.
- `POST /demo/reset` deletes all posts and records. Set `DEMO=false` to remove it and `/demo/samples`.
- Tables are created by Hibernate (`ddl-auto: update`). Move to Flyway before changing the schema with real data in it.

## Sample values to replace

- CO₂e factors: `Material.java`, from EPA WARM v16 (recycling or composting instead of landfilling)
- Sorting rules: `src/main/resources/guide-items.json` (Data team)
- Category, typical weight and names of what the AI recognises: `src/main/resources/ai/items.csv`. A draft, to be confirmed by the Data team

See [docs/API.md](docs/API.md) for the API and [docs/design.md](docs/design.md) for the decisions behind it. [docs/weight-and-co2.md](docs/weight-and-co2.md) ([한국어](docs/weight-and-co2.ko.md)) explains the weight estimates and CO₂e factors.
