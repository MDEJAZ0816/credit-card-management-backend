# Customer service

Set `DB_PASSWORD` and `JWT_SECRET` before starting the service. `JWT_SECRET` must be the same standard Base64-encoded signing key used by auth-service, with at least 32 decoded bytes.

Register and log in through auth-service, then send the bearer token to:

- `POST /api/customers/me` to create a profile (201; 409 if it already exists).
- `GET /api/customers/me` to retrieve the profile (404 if not created).
- `PUT /api/customers/me` to replace the editable profile fields.

POST and PUT accept `firstName` and `lastName` (required), plus optional `mobileNumber`, `address`, `city`, `state`, and `pincode`. The authenticated token's email identifies the profile and cannot be changed through these endpoints. Omitted optional fields are cleared by PUT. Each request must carry a valid, unexpired customer token; the service verifies it independently of the gateway.

Profiles are created separately after registration. The current authentication token uses email as its subject, so changing an account's email requires coordinated identity/profile migration; an immutable identity identifier should replace email before supporting email changes.
