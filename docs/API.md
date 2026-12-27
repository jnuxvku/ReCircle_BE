# API

JSON in and out. Weights are kilograms, days are `YYYY-MM-DD` and times `HH:mm` in Da Nang (UTC+7), timestamps are ISO 8601 UTC.

**Account:** send `Authorization: Bearer <key>` and `X-Role: resident` (default) or `X-Role: collector`. A device has one account per role under the same key. Classification, the guide, places, routes and photos need no account.

| Call | |
|---|---|
| `POST /accounts` | `{ "resident": "Green Turtle 27", "collector": "Red Crab 5" }`, returns `{ "key": "7KQ2M-..." }` once. The key is also the recovery code; case and dashes do not matter |
| `GET /me` | `{ "name": "Green Turtle 27" }` for the role in `X-Role` |
| `PATCH /me` | `{ "name": "..." }`, up to 24 characters |

**Admin:** `/admin/**` and `/demo/**` also need `X-Admin-Password`, URL-encoded.

**Errors:** `{ "code": "ALREADY_RESERVED", "message": "..." }`. Use `code` in programs.

| Status | Codes |
|---|---|
| 400 | `INVALID_REQUEST`, `INVALID_ROLE`, `INVALID_DATE`, `INVALID_PHOTO`, `PHOTO_TOO_LARGE`, `NOT_FOR_PICKUP` |
| 401 | `NO_ACCOUNT` |
| 403 | `WRONG_ROLE`, `NOT_YOURS`, `ADMIN_ONLY` (password missing or wrong), `ADMIN_OFF` (none set on the server) |
| 404 | `NOT_FOUND` |
| 409 | `ALREADY_RESERVED`, `WRONG_STATUS`, `NOT_PICKED_UP`, `ALREADY_DROPPED_OFF`, `ALREADY_REVIEWED` |
| 429 | `TOO_MANY_TRIES` (20 wrong admin passwords in a minute) |
| 502 | `AI_UNAVAILABLE`, `MAP_UNAVAILABLE` |

## Values

- `cat`: `recyclable` `food` `other` `hazard`
- `material`: `pet` `cardboard` `paper` `alu` `food` `other`
- post `status`: `posted` → `reserved` → `pickedUp` → `recycled`
- pickup `status`: `waiting` (the giver must accept) → `confirmed` → `completed`
- `windowIdx`: `0` today–Sat 17:00–20:00, `1` tomorrow 08:00–11:00, `2` weekend. Older posts only have this
- `windowFrom`, `windowTo`: the hours of every day the giver chose, `HH:mm`. Optional, but send both. They win over `windowIdx`

## Posts

| Call | Who | |
|---|---|---|
| `GET /posts?lat&lng&radius` | all | `posted` and `reserved` posts, newest first. `radius` in metres, optional |
| `GET /posts/mine` | all | The caller's own posts, any status |
| `GET /posts/{id}` | all | |
| `POST /posts` | resident | 201 |
| `POST` / `DELETE /posts/{id}/favorite` | all | Returns the post |
| `GET /photos/{id}` | all | Image bytes. Post `photos` are paths like `/photos/...` |

```json
{ "title": "12 PET bottles", "cat": "recyclable", "material": "pet", "kg": 0.4, "qty": 12,
  "windowIdx": 0, "windowFrom": "09:30", "windowTo": "21:00", "door": true, "area": "Hải Châu", "address": "24 Lê Duẩn, Hải Châu",
  "lat": 16.0713, "lng": 108.215, "photos": ["data:image/jpeg;base64,..."] }
```

`photos`: up to 5, JPEG, PNG or WebP, 2 MB each. A post in a response also has `giver`, `giverShares`, `owner` (`me` | `other`), `distM`, `saves`, `saved`, `createdAt`, `status`. `titleNames` (`en`, `vi`, `ko`) is there when the title is still a name the AI gives, so it can be shown in the reader's language. `giverShares` is how many posts the giver has made, `pickup.collectorPickups` how many pickups the collector has completed. `address` and `pickup` are present only for the giver and the collector (address: once the giver accepted).

## Pickups

A post has at most one active pickup, so pickups are addressed by post id.

| Call | Who | Body |
|---|---|---|
| `GET /pickups` | collector | |
| `POST /posts/{id}/reserve` | collector | `{ "date": "2026-12-24", "time": "18:00", "message": "..." }`. `date` defaults to today |
| `POST /pickups/{postId}/confirm` | giver | Accepts the collector, who then sees the address |
| `PATCH /pickups/{postId}` | giver or collector | `{ "time": "18:30", "date": "..." }`, `date` optional |
| `DELETE /pickups/{postId}` | giver or collector | 204, the post is free again |
| `POST /pickups/{postId}/complete` | collector | `{ "kg": 0.4, "scaleUsed": false, "sorted": "yes\|partly\|no", "photos": [] }` |
| `POST /pickups/{postId}/thanks` | giver | `{ "tag": "onTime\|friendly\|careful" }` |

## Drop-off and impact

`POST /dropoffs` (collector): `{ "scaleKg": 9.2, "postIds": ["p1", "p2"], "receipt": "data:image/..." }`, `receipt` optional. Leave out `scaleKg` when nothing was weighed: the estimates are kept and the pickups get `measured: false`

```json
{ "id": "...", "scaleKg": 9.2, "co2": 11.93, "items": [{ "postId": "p1", "estKg": 0.4, "finalKg": 0.43, "co2": 0.65 }] }
```

`GET /impact`: `{ co2, items, kg, points, confirmed, confirmedCo2, weekly[6], byMaterial }`. Every completed pickup counts with its estimated weight until a scale reading replaces it. `confirmed`: all of it was weighed. `confirmedCo2`: the weighed part. `weekly` ends with the current week (Monday to Sunday).

## Classification

`POST /classify`: `{ "image": "data:image/...", "hint": "ok|unsure|rejected" }`. `hint` only picks a sample result.

With a photo, the built-in model answers. JPEG or PNG, up to 4 megapixels, otherwise `400 INVALID_PHOTO`. Without a photo the result is a sample, with `itemKey` in place of `names`.

```json
{ "status": "ok", "cat": "recyclable", "material": "pet", "kg": 0.03, "qty": 1, "confidence": 94, "item": "Drink bottle", "names": { "en": "Drink bottle", "vi": "Chai nước uống", "ko": "음료수병" }, "guesses": [] }
{ "status": "unsure", "confidence": 52, "guesses": [] }
{ "status": "rejected", "reason": "hazard", "confidence": 80, "item": "Batteries", "names": {}, "guesses": [] }
```

`guesses` holds the 3 most likely items, best first: `{ "cat", "material", "kg", "confidence", "names" }`. `kg` is the typical weight of one item.

With `AI_SERVER_URL` set, this server sends `POST {AI_SERVER_URL}/classify` with `{ "image": "data:image/..." }` instead and passes the answer on. It must have the same form within 20 seconds; `qty`, `item`, `names` and `guesses` are optional, `reason` is `hazard` or `not-recyclable`. Anything else becomes `502 AI_UNAVAILABLE`.

## Places and routes

`GET /places?q=le duan`: up to 6 places in and around Da Nang, `[{ "name": "24 Đường Lê Duẩn", "area": "Hải Châu", "lat": 16.0716, "lng": 108.2219 }]`. Under 2 characters returns `[]`.

`POST /route`: `{ "points": [[16.061, 108.203], ...], "optimize": true }`, 2–25 points as `[lat, lng]`. The first and last points stay in place; `optimize` reorders those between.

```json
{ "order": [0, 2, 1, 3], "km": 4.3, "min": 11, "line": [[16.061, 108.203], [16.0612, 108.2034]] }
```

`order` holds indexes into `points`, `line` follows the roads, `min` is driving time only.

## Sorting guide and review

| Call | |
|---|---|
| `GET /guide/items?q&lang` | Common items, or a search in any language. `lang`: `en` `vi` `ko` |
| `POST /reviews` | `{ "confidence": 52, "photo": "data:image/..." }`, "Send to a reviewer" |
| `GET /admin/reviews` | `{ pending, reviewed, accuracy, items[] }` |
| `POST /admin/reviews/{id}` | `{ "correct": false, "label": "other" }`, returns the updated queue |

`accuracy` is the percentage of reviewed results that were right, `null` before the first review.

## Demo

Only with `DEMO=true` and the admin password. Both act on everyone's data and return 204.

| Call | |
|---|---|
| `POST /demo/reset` | Deletes all posts, pickups, drop-offs and reviews. Accounts stay |
| `POST /demo/samples` | Adds 5 sample posts and 3 reviews. Two of the posts and one pickup belong to the caller. Does nothing if they are already there |
