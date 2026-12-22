# Transaction service

The existing gateway routes `/api/transactions/**` to this service. It uses
Spring Boot 4.2, Java 21, Eureka, MySQL and the same JWT authentication as the
other services. Create an empty `creditcard_transaction_db` database, set
`TRANSACTION_DB_USERNAME`, `TRANSACTION_DB_PASSWORD` and the shared `JWT_SECRET`,
and optionally set `TRANSACTION_DB_URL` and `EUREKA_URL`. Flyway creates the
tables. The service listens on port 9084.

Authenticated customers can use `GET /api/transactions` with optional `cardId`,
`status`, `merchant`, `from`, `to`, `page` and `size` parameters. Times are ISO
instants, `from` is inclusive and `to` is exclusive; page size is at most 100.
`GET /api/transactions/{id}` returns the transaction and its status history.
Both queries are restricted to the JWT subject. Transactions are explicitly
marked `simulated`; amounts use fixed-precision decimals.

For synthetic local development only, start the card and transaction services
with Spring profile `local` and set `app.card-service.url` if card-service is
not at `http://localhost:9083`. Issue and activate a simulated card first.
The local-only `POST /api/transactions/simulations` accepts
`{"cardId":"<card UUID>","merchant":"Test Store","amount":12.50,"currency":"USD"}`.
The card service checks the caller owns an active card. The simulator creates a
pending authorization; `POST /api/transactions/simulations/{id}/post` and
`POST /api/transactions/simulations/{id}/reverse` transition pending
transactions and retain the original authorization and history. Each POST
requires an `Idempotency-Key` (1–128 ASCII letters, digits, periods,
underscores, colons or hyphens). Keys are per customer; different requests with
the same key conflict. A concurrent conflict can be retried with the same key.
Do not use the `local` profile or its database for real cardholder data.

This is a synthetic transaction query and lifecycle demonstration, **not an
authoritative ledger or production-ready processor integration**. Outside the
local profile no transaction ingestion or simulation endpoints are enabled.
Real processor ingestion, durable inbox/outbox, reconciliation, refund and
dispute flows, immutable customer identity, issuer/audience validation, and
security/PCI review are still required. No financial balances are calculated.
