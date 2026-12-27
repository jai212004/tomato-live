# Tomato Live: order dispatch backend

Spring Boot backend that takes food orders, matches each ready order to the nearest free rider within seconds, and makes sure no order goes to two riders and no rider goes over capacity.

**Live link:** https://tomato-live-a7zh.onrender.com
(free Render instance: the first request after 15 idle minutes can take up to a minute while it wakes up)

## Tech stack
- Java 21, Spring Boot 4.2.1 (Web MVC, Security, Validation, Data MongoDB, Data Redis)
- MongoDB Atlas: users, riders, restaurants, orders, offers
- Upstash Redis: rider locations (GEO), last-seen times, dispatch queue
- JWT auth (jjwt 0.13.0), roles CUSTOMER, RESTAURANT, RIDER, ADMIN
- Docker, deployed on Render

## Setup (local)
1. Java 21 and Maven (or use the included `./mvnw`).
2. Copy `.env.example` and fill in your own values. Set them as environment variables (IntelliJ run configuration, or `export` in a terminal).
3. Run:
   ```
   ./mvnw spring-boot:run
   ```
4. The API runs on `http://localhost:8080`.

## Environment variables
| Name | What it is |
|---|---|
| `MONGODB_URI` | MongoDB connection string (database `tomato_live`) |
| `REDIS_URL` | Redis connection URL (`rediss://...`) |
| `JWT_SECRET` | Base64 secret for signing JWTs (at least 256 bits) |
| `EVAL_ENABLED` | `true` turns on the test hook `POST /api/eval/actors`. Defaults to `false`. |
| `PAYMENT_WEBHOOK_SECRET` | Shared secret for the payment webhook signature |
| `PAYMENT_REQUIRED` | `true` (default): a restaurant can accept an order only after `payment.succeeded` arrived |

## Test logins
No fixed accounts are needed. Call the eval hook (it is on in the live deployment):
```
POST /api/eval/actors
{"riders": 2, "restaurants": 1, "customers": 1, "near": {"lat": 28.6, "lng": 77.2}, "rider_capacity": 2}
```
It returns an id and a ready JWT for each rider, restaurant and customer. Send the token as `Authorization: Bearer <token>`.

You can also sign up with `POST /api/auth/signup` (`{"name","email","password","role"}`) and log in with `POST /api/auth/login`.

## API
| Method | Path | Who | What |
|---|---|---|---|
| POST | `/api/auth/signup` | anyone | create a user (201) |
| POST | `/api/auth/login` | anyone | get a JWT |
| POST | `/api/eval/actors` | test hook | create riders, restaurants, customers with tokens (201, 404 when disabled) |
| POST | `/api/orders` | customer | place an order, header `Idempotency-Key` required (201) |
| GET | `/api/orders/{id}` | logged in | get an order (`id`, `status`, `total`, `riderId`, ...) |
| POST | `/api/orders/{id}/status` | by role | move the order through the state machine |
| GET | `/api/orders/{id}/track` | logged in | live tracking over SSE: event `update` with status, rider position and `eta_seconds` |
| POST | `/api/payments/webhook` | payment provider | signed webhook, header `X-Signature: t=<unix>,v1=<hex>` |
| POST | `/api/riders/{id}/location` | that rider | location ping `{"lat","lng"}` (204) |
| GET | `/api/riders/{id}/offers` | that rider | pending offers `{"offers":[{"offer_id","order_id"}]}` |
| POST | `/api/riders/{id}/offers/{offerId}/accept` | that rider | accept an offer (204, 409 if expired or taken) |

Errors use one format: `{"status": 404, "error": "not found", "message": "..."}`.

## End-to-end test
```
./dispatch-test.sh                                        # local
./dispatch-test.sh https://tomato-live-a7zh.onrender.com  # live
```
It runs the whole flow: eval hook, order, signed payment (plus a replay and a forged one), ACCEPTED, READY, offer, accept, a tracking stream with a rider ping, and the final order.

## Feature status
| Brief part | Status |
|---|---|
| M1 auth, roles, validation, one error format | Done |
| M2 state machine, cancellation rules, idempotent create | Done |
| M3 rider locations in Redis GEO, offline after 60 s silence | Done |
| M4 dispatch: nearest available rider, 30 s offer, next rider on timeout, safe under parallel accepts | Done |
| Eval hook and offers endpoint | Done |
| Deployment | Done |
| M5 live tracking over SSE, rider position and ETA | Done (ETA is to the pickup point; customer address is not modelled) |
| M6 payment webhook: HMAC-SHA256 signature, 5 minute replay window, idempotent by event id, accept only after payment | Done |
| M7 AI support | Not done |
| OpenAPI docs at `/docs` | Not done |

Known gaps: the order `total` comes from the client, and the webhook amount is stored but not yet compared with it.

## AI usage log
- I used Claude (Anthropic) as a tutor through the whole build: it explained concepts (JWT, Spring Security filters, Redis GEO, race conditions, atomic conditional updates), reviewed my pushed code, and pointed out bugs.
- I wrote the application code myself, step by step, after the explanation of each piece. For a few small pieces on the last day (the eval controller method), Claude gave the code and I typed it in.
- Bugs Claude helped me find: an old unique index on `idempotencyKey` left in Atlas (caused a 500), the GEO search `limit(10)` missing online riders when many stale riders sat at one spot (raised to 50), and typos in the eval hook record and property name.
- Written with Claude's help on the last day: the `Dockerfile`, `dispatch-test.sh`, live tracking (`TrackingService`, track endpoint) and payment webhook (`PaymentService`, `PaymentController`, `PaymentEvent`), plus the first drafts of this README and `ARCHITECTURE.md`. I tested each end to end and studied them line by line.
- The dispatch design (conditional updates with manual rollback) came from discussing options with Claude; I raised the transactions alternative myself and we kept conditional updates for simplicity.
