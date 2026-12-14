# Authentication and authorization implementation

## Implemented behavior

- Email/password registration and login use `app_users`, `customers`, `roles`,
  and `user_roles`. Passwords are encoded and checked with BCrypt.
- Successful login creates/rotates a server-side HTTP session. The session
  cookie is configured as HTTP-only and SameSite=Lax; enable
  `SESSION_COOKIE_SECURE` when serving over HTTPS.
- CSRF protection remains enabled. The browser obtains a token from
  `GET /api/auth/csrf` and sends it in the returned header for registration,
  login, logout, and all dispute writes.
- `CUSTOMER` can create disputes and access only disputes associated with the
  authenticated customer's linked account. The server derives the customer
  name and owner from the session; client-provided owner information is not
  trusted.
- `ANALYST` and `ADMIN` can list and read all disputes and update status.
  `ADMIN` alone can delete disputes.
- CORS allows only configured origins (`CORS_ALLOWED_ORIGINS`) and permits
  credentials. The application defaults to local development origins.
- Hibernate remains `ddl-auto=validate`. Flyway is included but disabled by
  default (`FLYWAY_ENABLED=false`).

## Security and integration boundaries

- Database persistence, Hibernate validation, actual browser cookies, and
  CORS behavior have not been verified against Neon. Assistant-side local
  checks did not have database variables and did not connect; a later
  user-run, read-only Neon preflight is documented in
  [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md). That preflight does not verify
  application startup, persistence, browser cookies, or CORS.
- The V1-V4 migrations remain unapplied and require schema/history preflight,
  an independently verified backup/branch, and explicit approval. See
  [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md).
- Email verification, OTP delivery, password reset, rate limiting, account
  lockout, and identity-provider integration are not implemented. V3's OTP and
  password-reset tables do not themselves implement those workflows.
- No transaction lookup/verification, evidence upload, or payment-source APIs
  are implemented. The frontend disables dispute submission from illustrative
  transaction records.
- Customer-scoped access to historical disputes with a null `customer_id`
  intentionally returns no customer-owned rows. Staff can still review them.

## Operational requirements

1. Keep database and application secrets in protected environment/secret
   storage; never log or commit them.
2. Do not enable Flyway against Neon until the read-only schema/history review,
   backup/branch verification, and exact migration approval are complete.
3. Use HTTPS and set `SESSION_COOKIE_SECURE=true` outside local development.
4. Configure explicit frontend origins; do not use wildcard origins with
   credentialed cookies.
5. Before production, add approved account recovery and abuse-prevention
   requirements and test session expiry, logout invalidation, CSRF, CORS, and
   role/ownership boundaries against the deployed configuration.
