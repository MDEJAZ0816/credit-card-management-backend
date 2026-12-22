# Limits service

The service follows the existing service layout, registers with Eureka as
`limits-service`, and is routed by the gateway at `/api/limits/**`. Create an
empty MySQL database named `creditcard_limits_db`; set `LIMITS_DB_USERNAME`,
`LIMITS_DB_PASSWORD`, and the shared base64 `JWT_SECRET`. Optionally set
`LIMITS_DB_URL` and `EUREKA_URL`. Flyway creates the tables. The service uses
port 9087.

Authenticated customers can read their own simulated account at
`GET /api/limits/cards/{cardId}`, request list or detail at
`GET /api/limits/requests` and `GET /api/limits/requests/{id}`, and the
account's history at `GET /api/limits/cards/{cardId}/history`. Lists support
`page` and `size` (maximum 100). Responses explicitly say `simulated`.

For **local synthetic use only**, start card-service and limits-service with
the `local` profile; set `app.card-service.url` if card-service is not at
`http://localhost:9083`. Issue and activate an owned synthetic card. Each
following POST requires a customer bearer token and `Idempotency-Key`.

1. Initialize using `POST /api/limits/simulations/accounts` with
   `{"cardId":"<card UUID>","creditLimit":5000.00,"usedAmount":1000.00}`.
   The initial usage is fixed demo input, not a balance from a ledger.
2. Submit `POST /api/limits/requests` with
   `{"cardId":"<card UUID>","requestedLimit":7000.00,"type":"TEMPORARY","durationDays":7,"reason":"Demo"}`.
   `type` is `TEMPORARY` or `PERMANENT`; omit `durationDays` for permanent
   requests. The request starts `PENDING` and does not change the limit.
3. Use `POST /api/limits/simulations/requests/{id}/decision` with
   `{"decision":"APPROVE"}` or `{"decision":"DECLINE"}`. This is a
   customer-operated **simulation**, not a real approval or issuer action.
4. Simulate a control with
   `POST /api/limits/simulations/cards/{cardId}/controls/{type}` and
   `{"enabled":false}`. Types are `ONLINE`, `CONTACTLESS`, `INTERNATIONAL`,
   and `CASH_ADVANCE`. These flags do not affect real card authorizations.

The fictional policy supports USD only, limits from 0.01 to 1,000,000.00,
and temporary durations from 1 to 30 days. The requested limit must differ
from the current limit and cover simulated usage. Only one request per card
may be pending. A new approval cannot be applied while a temporary limit is
active; declines are allowed. A temporary limit is effective immediately after
simulated approval and returns to the permanent limit at its recorded UTC
expiration, calculated on reads; no scheduled expiry event is published.
Available credit is `max(0, simulated limit - fixed simulated usage)`.
Initialization, requests, decisions and changed controls record history.

Keys are 1–128 ASCII letters, digits, periods, underscores, colons or hyphens
and are scoped per customer across all commands. Identical retries return
the original command result; reuse for different input conflicts. Concurrent
conflicts can be retried using the same key.

Outside `local`, write endpoints are not registered. Do not use the local
profile or its database for real customer data. This service does not connect
to an issuer, ledger, risk engine or real approval system. Production requires
authoritative account/available-credit integration, approved policy and
effective-date rules, step-up authentication, maker-checker authorization,
processor-confirmed controls, immutable customer identity, JWT issuer/audience
checks, reliable event delivery/reconciliation, and security/compliance review.
