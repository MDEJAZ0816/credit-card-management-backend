# Payment service

This service follows the other service layouts and registers with Eureka as
`payment-service`; the gateway already routes `/api/payments/**` to it. Create
an empty MySQL database named `creditcard_payment_db`, set
`PAYMENT_DB_USERNAME`, `PAYMENT_DB_PASSWORD` and the shared base64 `JWT_SECRET`.
Optionally set `PAYMENT_DB_URL` and `EUREKA_URL`. Flyway creates the tables.
The service listens on port 9085.

Authenticated customers can use `GET /api/payments?page=0&size=20` and
`GET /api/payments/{id}`. Results are scoped to the JWT subject; the detail
includes status history. Page size is limited to 100. Every result is marked
`simulated`.

For **local synthetic use only**, start both card-service and payment-service
with Spring profile `local`; set `app.card-service.url` if card-service is not
at `http://localhost:9083`. Issue and activate a simulated card first.
Blocked cards are also eligible for simulated payments. Submit
`POST /api/payments/simulations` with a customer bearer token, an
`Idempotency-Key` header and a JSON body such as:

```json
{"cardId":"<card UUID>","amount":12.50,"currency":"USD","scenario":"TIMEOUT_THEN_SUCCESS"}
```

Amounts must be positive, have at most 12 integer and 2 fractional digits,
and use USD. Scenarios `SUCCESS`, `DECLINE` and `TIMEOUT_THEN_SUCCESS` produce
synthetic `SUCCEEDED`, `FAILED` and `PENDING` statuses respectively. A
pending simulation can be resolved with
`POST /api/payments/simulations/{id}/reconcile`. Reconciliation is repeatable
and does not accept a client-supplied outcome. The simulation key must contain
1–128 ASCII letters, digits, periods, underscores, colons or hyphens; it is
scoped to the customer. Reusing it for different input returns a conflict.
Retry a concurrent conflict using the same key. Replays return the current
state, including any reconciliation, not necessarily the original response.

Outside `local`, simulation write endpoints are not registered. Do not enable
`local` or use its database with real customer data. No funds move, no funding
source is collected, and no card balance or ledger is updated; synthetic
success does not mean a real payment was made. This is not a production payment
processor: real payment provider and funding-token integration, account and
ledger validation, durable provider reconciliation, transactional outbox,
immutable customer identity, JWT issuer/audience checks, monitoring and
security/compliance review remain necessary.
