# Backend API testing guide

## Automated tests

From `dispute-management\backend`, run:

```powershell
.\mvnw.cmd clean test
```

Controller tests use MockMvc with a mocked service; service tests use mocked
repositories. These tests do not require Neon credentials and do not prove
live database persistence.

Last verified on 2026-12-09: **59 tests passed, 0 failures, 0 errors, 0
skipped** (4 auth-controller, 5 auth-service, 29 dispute-controller,
6 security-filter, and 15 dispute-service tests). The full suite was run with
`-DforkCount=0` because the default forked JVM terminated unexpectedly on the
installed JDK; no Spring Boot application or database connection was started.

The current suite exercises the documented routes and these behaviors:

- Valid dispute creation and invalid/missing request fields.
- Listing disputes and retrieving an existing or missing ID.
- PUT/PATCH status updates, null/invalid status, and a missing dispute.
- Deletion success and missing-dispute behavior.
- Reference lookup by path and query parameter, including a missing query
  parameter and unknown reference.
- Duplicate-reference conflict handling and sanitized malformed-JSON errors.
- Invalid path IDs.
- Anonymous and unknown-role access denial, customer scoping, analyst status
  access, customer write CSRF enforcement, and customer status-update denial.
- Authentication-controller and authentication-service behavior using mocks;
  these tests do not persist to a database.

## Manual requests

The request examples are in [sample-requests.http](sample-requests.http). They
can be used with a VS Code REST Client extension or adapted to Postman. Import
[openapi.yaml](openapi.yaml) into an API client to inspect the documented
contract.

Before sending requests:

1. Use only a team-approved non-production database whose schema has already
   passed the read-only review and matches the entities. See
   [BACKEND_SETUP.md](BACKEND_SETUP.md).
2. Confirm the selected database and schema. Flyway defaults to disabled and
   Hibernate validates; neither is a substitute for an approved migration.
3. Obtain a CSRF token and retain the session cookie before registration/login.
   The sample requests require a CUSTOMER session for customer actions and an
   ANALYST/ADMIN session for status updates; deletion is ADMIN-only.
4. Use a unique sample reference for POST requests. DELETE requests remove
   records; only use disposable test data.
5. Do not run write examples against Neon/production without explicit approval.
   Do not attach real credentials to a collection or export.

Expected outcomes for the examples:

| Operation | Expected status |
| --- | --- |
| Valid create | `201 Created` |
| Duplicate reference create | `409 Conflict` |
| Invalid create or malformed JSON | `400 Bad Request` |
| List and successful reads | `200 OK` |
| Missing record/reference | `404 Not Found` |
| PUT/PATCH with valid status | `200 OK` |
| PUT/PATCH with invalid status | `400 Bad Request` |
| Successful delete | `204 No Content` |
| Invalid numeric ID or missing required search query | `400 Bad Request` |

## Integration-test boundary

No live HTTP requests or persistence checks were run for this handover because
the database environment variables were unavailable. For a database-backed
check, use an approved disposable PostgreSQL database, set the environment
variables privately, start the application, then run the sample requests and
verify the created/updated/deleted rows using approved read-only checks. Record
the target environment and results; do not describe unit tests as live API or
database integration testing.

Postman and Newman command-line tools were not available in the execution
environment.
