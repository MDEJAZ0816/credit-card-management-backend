# Rewards service

This is a **local-only synthetic rewards simulator**, not a production rewards
programme. It registers as `rewards-service` on port 9088 and the gateway routes
`/api/rewards/**` to it. Create an empty MySQL database named
`creditcard_rewards_db` and set `REWARDS_DB_USERNAME`, `REWARDS_DB_PASSWORD`
and the shared base64 `JWT_SECRET`. `REWARDS_DB_URL` and `EUREKA_URL` are
optional. Flyway creates the tables. Java 21 is required.

Start the service with the `local` profile, together with the local card and
transaction services. Their URLs default to `http://localhost:9083` and
`http://localhost:9084` and can be overridden using `app.card-service.url`
and `app.transaction-service.url`. All endpoints require a customer bearer
token; all POSTs require an `Idempotency-Key` of 1–128 ASCII letters, digits,
periods, underscores, colons or hyphens. Keys are per customer across all
operations. Repeating the same command returns its original result; using the
same key for different input conflicts. Concurrent conflicts can be retried
with the same key.

1. Create a simulated account using `POST /api/rewards/simulations/accounts`
   with `{"cardId":"<card UUID>"}`. Card-service must confirm an active card
   owned by the caller.
2. Accrue using `POST /api/rewards/simulations/accruals` with
   `{"cardId":"<card UUID>","transactionId":"<transaction UUID>"}`. The
   transaction service must confirm an owned, posted, synthetic USD transaction
   on that card. Each transaction can accrue only once.
3. Read the balance at `GET /api/rewards/cards/{cardId}`, the paginated ledger
   at `GET /api/rewards/cards/{cardId}/ledger` (`page`, `size`, maximum 100),
   and the fictional catalogue at `GET /api/rewards/catalogue`.
4. Simulate redemption with `POST /api/rewards/simulations/redemptions`,
   `{"cardId":"<card UUID>","item":"SAMPLE_DONATION"}` or `SAMPLE_VOUCHER`.
   Nothing is actually donated or fulfilled.
5. To undo an entirely unspent, unexpired accrual, use
   `POST /api/rewards/simulations/cards/{cardId}/accruals/{accrualId}/reversal`.
   This is a manual simulation, not verification of a refund. Partial, spent,
   or expired accruals cannot be reversed.
6. To record expiry in the ledger, call
   `POST /api/rewards/simulations/cards/{cardId}/expiry`. This records the
   remaining expired points; no scheduler invokes it. Expired points are
   excluded from balances and redemptions even before expiry is recorded.

Fictional `synthetic-v1` policy awards one point for each whole USD in an
eligible transaction, capped at 1,000,000,000 points per transaction.
Transactions below one USD are ineligible. Points expire 365 days after
accrual. A sample donation costs 100 points and a sample voucher costs 500.
Redemption uses the earliest-expiring unspent points. Ledger entries and point
allocations are append-only; writes lock the account and are transactional.
The source transaction is checked at accrual time only: there is no event
consumer, automatic adjustment or authoritative reconciliation if it changes.

Write endpoints are not registered outside the `local` profile. Do not use the
simulator or its database for real customer data. Production requires approved
versioned programme policy, authoritative posted transaction and refund
events, partial and spent-point reversal/debt rules, reliable event delivery
and reconciliation, expiry scheduling, real fulfilment, immutable customer
identity, stronger JWT validation, appropriate authorization and security
review. This implementation has not been validated for production use.
