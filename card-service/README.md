# Card service

The gateway already routes `/api/cards/**` to `card-service`. Start MySQL with an
empty `creditcard_card_db` database, and set `CARD_DB_URL`, `CARD_DB_USERNAME`,
`CARD_DB_PASSWORD` and the same base64 `JWT_SECRET` used by auth-service.
Flyway creates the service-owned tables. Start Eureka and run this service with
Spring profile `local` for the synthetic processor (`server.port=9083`).
Without that profile all processor operations fail closed with 503.

Customer JWTs are required. The JWT subject is the owner, not a client-provided
customer ID. `GET /api/cards?page=0&size=20` lists owned masked cards and
`GET /api/cards/{id}` retrieves one. Submit `POST /api/cards/requests` with
`{"type":"VIRTUAL"}` or `{"type":"PHYSICAL"}`, then
`POST /api/cards/{id}/activate` and `POST /api/cards/{id}/freeze`.
Each POST requires an `Idempotency-Key` header (1–128 ASCII letters, digits,
periods, underscores, colons or hyphens). Keys are scoped to the JWT subject;
reusing one for different input returns 409. Concurrent submissions can return
409 and should be retried using the same key. Command responses contain the
card ID and the status at the time of the original command. A freeze is only
allowed for active cards. The simulator always uses synthetic last four `0000`.

**Not production-ready:** the simulator is for local synthetic data only. This
service has no real issuer adapter, account/eligibility verification, customer
profile lookup, MFA/step-up, outbox publishing, reconciliation, replacement,
unfreeze, or production auditing/monitoring. The existing JWT uses an email
subject rather than an immutable customer identity and lacks issuer/audience
checks. A real integration must address these gaps, implement durable provider
idempotency and uncertain-outcome reconciliation before making external calls,
and undergo security and PCI review. Do not enable the local profile in shared
or production environments. PAN, CVV and provider tokens must not be sent to
these APIs.
