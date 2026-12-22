# Notification service

This service is a **local-only notification simulator**, not a production
delivery system. It registers as `notification-service` on port 9090; the
gateway routes `/api/notifications/**` to it. Create an empty MySQL database
named `creditcard_notification_db`, and set `NOTIFICATION_DB_USERNAME`,
`NOTIFICATION_DB_PASSWORD` and the shared base64 `JWT_SECRET`. Optionally set
`NOTIFICATION_DB_URL` and `EUREKA_URL`. Flyway creates the tables. Java 21 is
required.

Start with the `local` profile and synthetic data only. Every endpoint requires
a customer bearer token. All write endpoints are disabled outside `local`.
Writes require `Idempotency-Key`: 1–128 ASCII letters, digits, periods,
underscores, colons or hyphens. Keys are scoped per customer across all
operations. Identical retries return the original result, while reuse for
different input conflicts. Concurrent conflicts can be retried with the same
key.

1. Read simulated channel preferences using `GET /api/notifications/preferences`.
   In-app is enabled; email and SMS default to disabled. Change the two
   external-channel flags with `PUT /api/notifications/preferences`, for
   example `{"emailEnabled":true,"smsEnabled":false}`. These local flags do
   not represent real consent or verified contact details.
2. Queue a sample message using `POST /api/notifications/simulations` and
   `{"eventId":"<random UUID>","template":"FRAUD_ALERT_RAISED","channel":"IN_APP"}`.
   Templates are `CARD_ISSUED`, `PAYMENT_STATUS_CHANGED`,
   `STATEMENT_PUBLISHED`, `REWARD_UPDATED`, and `FRAUD_ALERT_RAISED`.
   Channels are `IN_APP`, `EMAIL`, and `SMS`. Event IDs are demo inputs and
   **are not verified against another service**. A customer/event/channel
   combination is unique. Disabled external channels create a `SUPPRESSED`
   record; enabling a channel later does not resend it.
3. Simulate an attempt with `POST /api/notifications/simulations/{id}/attempts`
   and `{"outcome":"SUCCESS"}`, `RETRYABLE_FAILURE`, or `PERMANENT_FAILURE`.
   A successful simulation is `SIMULATED_DELIVERED` and its `SIM-` reference
   is **not a provider receipt**. No email or SMS is sent. A retryable failure
   enters `RETRY_PENDING` for 30 seconds after the first attempt and 60 seconds
   after the second; the third failure or a permanent failure enters
   `DEAD_LETTER`. Attempts must be invoked manually when due; there is no
   worker, queue, automatic retry or dead-letter replay. If an external channel
   is disabled before an attempt, it is suppressed instead.
4. Read your notifications using `GET /api/notifications` and
   `GET /api/notifications/{id}`. Delivery-attempt history is available at
   `GET /api/notifications/{id}/attempts`. Lists accept `page` and `size`
   (maximum 100). Responses are labeled `simulated`. For a simulated delivered
   in-app message, use `POST /api/notifications/{id}/read` to mark it read.

Messages use fixed, versioned, privacy-safe sample templates and accept no
free-form content, PAN, CVV, destination address, or transaction payload.
There is no event-broker consumer, automatic integration with fraud, payments,
or other services, provider delivery, verified destination, external receipt,
or production consent handling. `DEAD_LETTER` is a database status, not a
broker DLQ. Production requires authenticated service events with inbox/outbox
deduplication, approved templates and consent rules, reliable asynchronous
workers and controlled replay, provider integration and receipt verification,
observability, retention, access controls, immutable customer identity,
stronger JWT validation and security/privacy review. Do not use this simulator
or its database for real customer data.
