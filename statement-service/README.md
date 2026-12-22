# Statement service

The service follows the existing service structure, registers as
`statement-service`, and is routed by the gateway at `/api/statements/**`.
Create an empty MySQL database named `creditcard_statement_db`, set
`STATEMENT_DB_USERNAME`, `STATEMENT_DB_PASSWORD` and the shared base64
`JWT_SECRET`; optionally set `STATEMENT_DB_URL` and `EUREKA_URL`. Flyway
creates the schema. The service listens on port 9086.

Authenticated customers can list their own statements using
`GET /api/statements?page=0&size=20` (optional `cardId`), retrieve a snapshot
and its lines with `GET /api/statements/{id}`, or download an authenticated,
non-cacheable PDF at `GET /api/statements/{id}/document`. Successful document
generation is recorded in the statement database. Page size is at most 100.

For **local synthetic use only**, start both card-service and statement-service
with Spring profile `local`. Set `app.card-service.url` if card-service is not
at `http://localhost:9083`. An owned synthetic card must exist. Submit
`POST /api/statements/simulations` with a customer bearer token, an
`Idempotency-Key` header and a JSON body such as:

```json
{
  "cardId": "<card UUID>",
  "cycleStart": "2026-09-01",
  "cycleEnd": "2026-10-01",
  "currency": "USD",
  "openingBalance": 100.00,
  "lines": [
    {"occurredOn": "2026-09-10", "type": "PURCHASE", "description": "Example store", "amount": 20.00},
    {"occurredOn": "2026-09-20", "type": "PAYMENT", "description": "Example payment", "amount": 10.00}
  ]
}
```

Cycle start is inclusive and end exclusive; cycles may span at most 366 days.
The supplied synthetic lines (up to 100) must fall within the cycle. Types
are `PURCHASE`, `FEE`, `INTEREST`, `CREDIT` and `PAYMENT`. Positive line
amounts and the opening balance have at most 12 integer and 2 fractional
digits; only USD is supported. Descriptions are 1–60 printable ASCII
characters. `synthetic-v1` adds purchases, fees and interest, subtracts
credits and payments, sets minimum due to 10% of a positive closing balance
(rounded half-up), and sets due date to 21 days after cycle end. These are
fictional rules, not a financial policy.

Keys contain 1–128 ASCII letters, digits, periods, underscores, colons or
hyphens and are scoped per customer. Identical retries return the same
snapshot; changed input returns a conflict. An exact customer/card/cycle
combination can be created only once; overlapping but nonidentical cycles are
not prevented. Snapshots cannot be edited or corrected through this API.
Outside `local`, simulation creation is not registered.

**This is not a real statement or a production billing system.** The inputs
are caller-supplied synthetic data, not transaction-service, payment-service,
or an authoritative ledger; the PDF must not be used as a bill or financial
record. Do not use the local profile or its database for real customer data.
Actual billing requires approved cycle, interest, fee and minimum-due rules,
a stable authoritative ledger snapshot, reconciliation, controlled
corrections, event delivery, document-retention and access-audit controls,
immutable customer identity, JWT issuer/audience checks, and security and
compliance review.
