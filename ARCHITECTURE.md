# Architecture

## Diagram
```
 Customer / Restaurant / Rider apps
               |  HTTPS + JWT
               v
 +--------------------------------------------+
 |  Spring Boot app (one deployable)          |
 |                                            |
 |  JwtFilter -> SecurityConfig (roles)       |
 |                                            |
 |  AuthController   OrderController          |
 |  RiderController  EvalController           |
 |        |                |                  |
 |  AuthService     OrderService ---push--+   |
 |  RiderService    OfferService          |   |
 |        |                ^              v   |
 |        |                |      DispatchWorker (@Scheduled 1 s)
 |        |                |        - tick(): pop queue, find rider, create offer
 |        |                |        - expireOffers(): expire after 30 s, requeue
 +--------|----------------|--------------|---+
          v                v              v
   Upstash Redis                    MongoDB Atlas
   riders:geo (GEO set)             users, riders, restaurants,
   rider:lastseen:{id}              orders, offers
   dispatch:queue (list)
```

## Flow of one order
1. Customer: `POST /api/orders` with `Idempotency-Key`. Same key from the same customer returns the same order (unique compound index on customerId + idempotencyKey).
2. Payment provider calls `POST /api/payments/webhook`. The signature `HMAC-SHA256(secret, "<t>.<raw body>")` is checked in constant time, old timestamps (over 5 minutes) are rejected, and the event id is stored as a document `_id`, so a replayed event is ignored. The order is marked paid.
3. Restaurant: PLACED -> ACCEPTED (only if paid) -> READY. On READY the order id is pushed to `dispatch:queue`. Dispatch never runs inside the HTTP request.
4. `DispatchWorker.tick()` pops up to 20 orders every second, reads the restaurant's location, and runs a Redis GEOSEARCH for riders within 5 km, nearest first (up to 50).
5. It skips riders that are offline (no ping for 60 s), already offered this order, missing, or full. The first rider left gets an Offer that expires in 30 s. If nobody fits, the order goes back to the queue.
6. Rider: `GET /offers`, then `POST /offers/{id}/accept`.
7. `expireOffers()` runs every second: a PENDING offer past its time becomes EXPIRED and the order is requeued for the next rider.

8. Tracking: `GET /api/orders/{id}/track` opens an SSE stream. Every status change and every location ping of the order's rider pushes an `update` event with the rider position and an ETA to pickup (distance / 20 km/h).

## Data model
- **User:** id, name, email (unique), password (BCrypt), role
- **Rider:** id (same as the User id), capacity, activeOrders
- **Restaurant:** id (same as the User id), name, lat, lng
- **Order:** id, customerId, restaurantId, riderId, status, total, idempotencyKey. Unique index (customerId, idempotencyKey).
- **Offer:** id, orderId, riderId, status (PENDING, ACCEPTED, EXPIRED), expiresAt
- **PaymentEvent:** id (the webhook event id), orderId, amount, receivedAt
- **Order** also has `paid`
- **Redis:** `riders:geo` GEO set of rider positions; `rider:lastseen:{id}` timestamp; `dispatch:queue` list of order ids

## How double assignment is prevented
Accept runs three conditional updates in MongoDB. Each one checks and changes in a single atomic step:
1. Rider: `activeOrders + 1` only if `activeOrders < capacity`. Fails -> 409, nothing changed.
2. Offer: PENDING -> ACCEPTED only if still PENDING and not expired. Fails -> undo step 1, 409.
3. Order: set `riderId` only if the order is READY and `riderId` is null. Fails -> undo step 1, mark the offer EXPIRED, 409.

So two riders can race for one order, but only one update can win. The timeout uses the same idea: `expireOffers` sets EXPIRED only if the offer is still PENDING, and requeues only when that update changed the document. If accept and expiry land at the same moment, whichever runs first wins and the other changes nothing. A late accept gets 409.

## Trade-offs
- **Conditional updates + manual rollback, not transactions.** MongoDB multi-document transactions would also work, but need a transaction manager, hold locks longer and need retries on write conflicts. Each single-document conditional update is already atomic.
- **Redis GEO for locations.** Pings every 5 s from many riders are cheap writes in memory, and GEOSEARCH answers "who is near" fast. Offline is decided by a last-seen key, not by removing the rider from the map.
- **Polling worker with a Redis list.** Simple and keeps dispatch out of HTTP requests. With several app instances, a blocking pop or a stream with consumer groups would be the next step.
- **One deployable with clear modules**, as the brief allows, to keep deployment simple.
- **SSE, not WebSocket, for tracking:** updates only flow server to client, and SSE works over plain HTTP. Open connections live in memory, so with several instances a Redis pub/sub fan-out would be needed.
- **Not built yet:** AI support, OpenAPI docs.
