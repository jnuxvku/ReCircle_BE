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
- **Hand-over posts** wait for the giver to confirm the time. "Leave at the door" posts are confirmed at once.
- **Address:** only the giver and the collector with a confirmed pickup get it. Everyone else gets coordinates rounded to about 110 m. `PostViews` decides this for every endpoint.
- **Weights:** the scale reading is split by each pickup's weight. Final weight and CO₂e are stored at the drop-off and never recalculated.
- **AI:** the app always calls this server, which forwards the photo to `AI_SERVER_URL`.

## Not included

Login, Zalo, deployment, payments, chat, route optimisation (stops are in time order).
