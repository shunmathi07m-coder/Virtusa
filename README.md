# Dispute Backend

Spring Boot 4.2.0 REST backend for the Virtusa Dispute Management System.

## Requirements

- Java 21 or later
- Maven Wrapper included in this project
- PostgreSQL database for application startup

## Configure the database

Set these environment variables in the shell that will run the application:

- `DB_URL`: PostgreSQL JDBC URL, for example `jdbc:postgresql://HOST/DATABASE?sslmode=require`
- `DB_USERNAME`: database username
- `DB_PASSWORD`: database password

Do not put real credentials in this file or commit them to source control. The application uses Hibernate `validate`; create the `disputes` table through an approved database migration before starting with a database. Hibernate will not create or update tables.

## Build and test

From this directory, run:

```powershell
.\mvnw.cmd clean test
```

For environment variable setup, application startup, and API testing steps, see
[Backend setup](docs/BACKEND_SETUP.md) and
[API testing guide](docs/API_TESTING.md).

## REST endpoints

The API base path is `/api/disputes`.

- [API documentation](docs/API_DOCUMENTATION.md)
- [OpenAPI specification](docs/openapi.yaml)
- [Sample HTTP requests](docs/sample-requests.http)
- [Database schema and migration review](docs/DATABASE_SCHEMA.md)
- [Team module integration matrix](docs/TEAM_INTEGRATION.md)
- [Security decision record](docs/SECURITY_DECISIONS.md)
- [Member 1 handover](docs/MEMBER_1_HANDOVER.md)

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/disputes` | Create a dispute |
| `GET` | `/api/disputes` | List disputes |
| `GET` | `/api/disputes/{id}` | Get a dispute by ID |
| `PUT` | `/api/disputes/{id}/status` | Update a dispute's status |
| `PATCH` | `/api/disputes/{id}/status` | Update a dispute's status |
| `DELETE` | `/api/disputes/{id}` | Delete a dispute |
| `GET` | `/api/disputes/reference/{referenceNo}` | Find by reference number |
| `GET` | `/api/disputes/search?referenceNo={referenceNo}` | Find by reference number |

Creation requests require `referenceNo`, `transactionId`, `amount`, and
`reason`; the server obtains `customerName` from the authenticated customer
account. Status updates accept `OPEN`, `UNDER_REVIEW`, `RESOLVED`, or
`REJECTED`. Customers can access only their own disputes; analysts and admins
can list and update disputes; only admins can delete them. Unsafe requests
require a CSRF token. See [API documentation](docs/API_DOCUMENTATION.md) for
authentication, cookie, and request details.
Reference numbers are unique; a duplicate returns HTTP `409 Conflict`.

## Database migrations (draft; approval required)

See the [database schema and migration review](docs/DATABASE_SCHEMA.md) for the
current entity mapping, proposed V2 data dictionary/ER diagram, read-only Neon
inspection queries, and unresolved design decisions.

The Boot-managed Flyway starter is present, but Flyway is opt-in and defaults to
disabled with `FLYWAY_ENABLED=false`. The migration scripts under
`src/main/resources/db/migration/` are review drafts; they have not been run
against Neon. Keep `spring.jpa.hibernate.ddl-auto=validate`. Do not enable
Flyway against Neon until the live schema and migration history have been
inspected read-only, a verified backup/branch is available, and the exact
migration sequence is approved.

The Spring Boot 4.2.0 dependency management provides Flyway 12.11.0. When the team
approves Flyway activation, use the Boot-managed
`org.springframework.boot:spring-boot-starter-flyway` and
`org.flywaydb:flyway-database-postgresql` dependencies without overriding their
versions. Flyway PostgreSQL support is a separate module.

### Migration sequence

1. `V1__bootstrap_existing_dispute_schema.sql` is for an empty development/test
   database only. For an existing database, V1 must not run unbaselined.
2. No V1.1 migration file is present in the migration directory.
3. `V2__add_dispute_management_tables.sql` creates the proposed support and
   authentication tables and adds nullable links to `disputes`. Its table and
   column creation statements are not generally idempotent.
4. `V3__add_customer_authentication.sql` adds customer/authentication fields,
   OTP and password-reset tables, and seeds the three roles. It assumes the
   preceding base tables exist.
5. `V4__ensure_customer_authentication_schema.sql` reconciles tables in the
   `public` schema, updates null timestamp/default fields, and seeds roles. It
   has unresolved constraint-detection risks; do not apply it until its review
   findings and the actual target schema have been resolved.
6. For an existing database, baseline only after confirming the existing
   `disputes` table matches V1 and checking every V2-V4 target table, column,
   constraint, and index. No baseline or migration has been performed.

Configure Flyway connection settings from protected environment/secret storage,
not source control or committed configuration. Review `flyway info` and `flyway
validate` before the approved `baseline` or `migrate` operation. Do not let normal
application startup trigger migrations against Neon before approval.

### Data preservation and unresolved design decisions

The current entity maps `transaction_id` and `reason` as strings and `customer_name`
as a string. V2 preserves these columns and existing values. It adds nullable
`transaction_record_id`, `reason_id`, and `customer_id` links; no rows are
automatically associated with new transaction, reason, or customer records.
Application code is not yet mapped to these new relations.

Before any backfill or making these relations mandatory, the team must decide how
to reconcile existing transaction identifiers with transaction records, how to
map free-text reasons to the reason catalogue, how to identify customer records
from existing names, and whether canonical legacy values remain stored. Also
approve the proposed user/role fields, evidence storage-key convention, merchant
response shape, notification recipient/channel model, audit retention, and any
required seed data. No user, role, customer, transaction, or reason records are
invented by these migrations.

PostgreSQL DDL is transactional under Flyway in normal operation, but rollback
must use a reviewed forward migration or a verified backup/restore procedure;
do not manually drop tables or constraints to roll back. Back up the target
database and test restoration before applying V2. These scripts are proposals,
not proof that the live schema matches them.
