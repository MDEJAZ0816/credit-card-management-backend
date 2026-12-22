# Fraud service

This service implements a **local-only synthetic alert and case workflow**,
following the case-study boundaries. It is not a real fraud engine and is not
production-ready. It registers as `fraud-service` on port 9089; the gateway
routes `/api/fraud/**` to it. Create an empty MySQL database named
`creditcard_fraud_db`, then set `FRAUD_DB_USERNAME`, `FRAUD_DB_PASSWORD`, and
the shared base64 `JWT_SECRET`. `FRAUD_DB_URL` and `EUREKA_URL` are optional.
Flyway creates the tables; Java 21 is required.

Start this service and transaction-service with the `local` profile and use
synthetic data only. The transaction URL defaults to `http://localhost:9084`;
set `app.transaction-service.url` to override it. Every endpoint requires a
customer bearer token. All writes are available **only** in the `local`
profile and require `Idempotency-Key`: 1–128 ASCII letters, digits, periods,
underscores, colons or hyphens. Keys are scoped per customer across all
commands. Identical retries return the original result, while reuse with
different input conflicts. Concurrent conflicts can be retried with the same
key.

1. Raise a test alert with `POST /api/fraud/simulations/alerts` and
   `{"transactionId":"<transaction UUID>"}`. Transaction-service verifies
   ownership and the service accepts only a synthetic `AUTHORIZED_PENDING` or
   `POSTED` transaction. An individual transaction can have only one alert.
   Creating an alert is a manual simulation, not a risk assessment.
2. Read owned alerts at `GET /api/fraud/alerts` or
   `GET /api/fraud/alerts/{id}`, and their history at
   `GET /api/fraud/alerts/{id}/history`. Lists support `page` and `size`
   (maximum 100). Responses include `simulated: true`.
3. Use `POST /api/fraud/alerts/{id}/response` with
   `{"response":"RECOGNIZED"}` or `{"response":"NOT_RECOGNIZED"}`.
   A denial creates an urgent simulated case, visible in the alert detail.
   It does **not** freeze a card, contact a customer, or notify an analyst.
   The case reports `protectiveAction: "NOT_PERFORMED"`.
4. For a demo only, the same customer can simulate analyst case changes with
   `POST /api/fraud/simulations/cases/{id}/status` and
   `{"status":"INVESTIGATING"}`, then `CONFIRMED` or `NOT_FRAUD`, then
   `CLOSED`. These are **not** real analyst decisions. The disposition remains
   visible after closure. Customer response and simulated transitions are
   recorded in the alert history with timestamp, channel, actor type, and
   case reference. Alert status and case disposition are distinct: a denial
   is not a confirmed fraud finding.

No automatic scoring, event ingestion, notification delivery, real case queue,
step-up verification, card freeze, replacement, or processor integration is
implemented. An urgent case is a local database record only. Real deployment
requires an approved risk and protective-action policy, authoritative
processor events, secure delivery and replay handling, customer step-up,
independently authenticated and authorized analysts, actual card-control and
notification integrations with reconciliation, restricted auditable access,
immutable customer identifiers, JWT issuer/audience validation, and security,
privacy and operational review. Do not use the simulator database for real
customer or cardholder data.
