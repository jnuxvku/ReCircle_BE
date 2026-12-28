# Design

**Goal:** make the ReCircle demo work end to end between a resident and a collector:
photo → AI result → post → reservation → pickup → scrap dealer → confirmed CO₂e.

## Approaches

| Option | For | Against |
|---|---|---|
| **Spring Boot (chosen)** | Transactions and row locks suit reservations and status rules; the backend owner prefers it | The AI model needs its own server |
| FastAPI | Same language as the AI model | The model is built separately anyway |

## Decisions

- **Status:** `posted → reserved → pickedUp → recycled`. Only `Post.move` changes it. Cancelling a reservation returns the post to `posted`.
- **Double reservations:** every change locks the post row, so one of two simultaneous requests gets `409 ALREADY_RESERVED`.
- **Every reservation waits for the giver to accept,** "leave at the door" ones too. In the December 2026 survey, 13 of 20 Da Nang residents did not like sharing their home location with a collector. Sample posts have nobody to accept, so those are accepted at once.
- **Accounts** are anonymous and made on first use: a nickname per role and one random key per device, which is also the recovery code. The server stores only its hash. No name, phone number, email or gender is asked for.
- **Admin** calls need one team password (`ADMIN_PASSWORD`). Without it they are closed.
- **Address:** only the giver and the collector whose pickup the giver accepted get it. Everyone else gets coordinates rounded to about 110 m. `PostViews` decides this for every endpoint.
- **Weights:** the scale reading is split by each pickup's weight. Final weight and CO₂e are stored at the drop-off and never recalculated.
- **AI:** the app always calls this server, which runs the model itself: one service to deploy and wake up. `AI_SERVER_URL` moves it to another server if it outgrows this one.

## Not included

Verified identity, Zalo login, deployment, payments, chat, route optimisation (stops are in time order).
