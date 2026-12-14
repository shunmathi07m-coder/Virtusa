# Neon Read-Only Preflight Report

**Report updated:** 2026-12-11 21:20:32 +05:30  
**Latest successful preflight date/time:** Not recorded; the follow-up response supplied `now`, not a timestamp  
**Result:** **BLOCKED — live read-only findings are available, but migration history is inaccessible and migration readiness remains unresolved**

## Successful run and output provenance

The supplied output ends with this terminal confirmation:

> PREFLIGHT SUCCESS: Inspection completed using a JDBC read-only transaction and a role with no detected write privileges. Only SELECT queries were executed.

The output confirms that the utility completed, the JDBC transaction was
read-only, and the role had no detected write privileges. The initial excerpt
started at `=== Tables in user schemas ===`; a follow-up supplied the
connection-summary lines. No recorded inspection timestamp was provided.

The output destination was checked in [run-neon-preflight.ps1](../tools/run-neon-preflight.ps1) and [NeonPreflight.java](../tools/NeonPreflight.java):

- The PowerShell runner invokes Java and streams its standard output to the terminal. It does not redirect or save the inspection output.
- The Java utility prints connection details, tables, columns, constraints, indexes, Flyway history, and row counts to standard output.
- The runner creates compiled `.class` files under `backend/target/neon-preflight-classes`; these are not inspection results. No captured stdout was available among the artifacts examined.
- The supplied standard output is therefore the source for the fresh schema results below. Its missing timestamp and contradictory inventory prevent a full readiness determination.

## Fresh results in the supplied output

| Requested result | Available evidence |
| --- | --- |
| Connection completed | Yes |
| Database | `neondb` |
| PostgreSQL version | `18.7` (`PostgreSQL 18.7 (1a43115)`, 64-bit, aarch64 Linux build) |
| Connected role | `virtusa_preflight_ro` |
| Current schema / search path | `public` / `"$user", public` |
| JDBC read-only / transaction read-only | `true` / `on` |
| Database `TEMPORARY` privilege | `true` |
| Write-privilege verification | `PASS`; no write privileges detected |
| Complete `public` application-table inventory | Conflicting; see inventory notes below |
| `public.flyway_schema_history` | Conflicting catalog evidence; history rows unavailable |
| `public.disputes` row count | `3` |
| `app_users`, `customers`, `roles`, `user_roles` | Present in constraints/index metadata |
| `status_history` | Present in constraints/index metadata |
| Successful-run timestamp | Not recorded; the response supplied `now` |

### Public relation inventory and visibility discrepancy

The `information_schema.tables` section lists only `public.disputes`, and the
`information_schema.columns` section includes columns only for that table.
However, the later `pg_catalog` constraints and index sections show relations
for the following public objects:

`app_users`, `audit_events`, `case_notes`, `customer_cards`, `customers`,
`dispute_reasons`, `disputes`, `evidence`, `flyway_schema_history`,
`merchant_responses`, `notifications`, `otp_verifications`,
`password_reset_tokens`, `roles`, `status_history`, `transactions`, and
`user_roles`.

This is not a consistent complete inventory. It may reflect differences in
catalog visibility for the restricted role or an incomplete excerpt; the
available output does not establish which. Treat these additional names as
catalog evidence, not proof that the role can inspect or count their rows.
`customer_cards` is not among the tables attributed to V1-V4 in the local
migration review and requires investigation; do not alter it.

### Fresh `public.disputes` columns

| Column | Type | Nullability | Identity/default |
| --- | --- | --- | --- |
| `id` | `bigint` | `NOT NULL` | `GENERATED ALWAYS AS IDENTITY` |
| `reference_no` | `varchar(64)` | `NOT NULL` | None |
| `customer_name` | `varchar(255)` | `NOT NULL` | None |
| `transaction_id` | `varchar(128)` | `NOT NULL` | None |
| `amount` | `numeric(19,2)` | `NOT NULL` | None |
| `reason` | `varchar(2000)` | `NOT NULL` | None |
| `status` | `varchar(32)` | `NOT NULL` | `'OPEN'::character varying` |
| `created_at` | `timestamp with time zone` | `NOT NULL` | `now()` |
| `updated_at` | `timestamp with time zone` | `NOT NULL` | `now()` |
| `customer_id` | `bigint` | Nullable | None |
| `transaction_record_id` | `bigint` | Nullable | None |
| `reason_id` | `bigint` | Nullable | None |

The reported `public.disputes` constraints are: primary key on `id`; unique
constraint on `reference_no`; check `amount > 0`; a status check permitting
`OPEN`, `UNDER_REVIEW`, `RESOLVED`, and `REJECTED`; and validated foreign keys
from `customer_id` to `customers(id)`, `reason_id` to
`dispute_reasons(id)`, and `transaction_record_id` to `transactions(id)`.
Required base columns are `NOT NULL`; the three relationship columns are
nullable. Reported indexes include the primary-key and reference unique
indexes, plus indexes on `customer_id`, `reason_id`, and
`transaction_record_id`.

### Flyway-history discrepancy

The Flyway-history section says `No flyway_schema_history table found in user
schemas.` Yet the constraints section lists
`public.flyway_schema_history.flyway_schema_history_pk`, and the index section
lists its primary-key index and `flyway_schema_history_s_idx`. Thus catalog
metadata indicates a `public.flyway_schema_history` relation while the
utility's `information_schema.tables` lookup did not find it. The history
contents/version are **unknown**; do not treat Flyway history as absent and do
not baseline until this discrepancy is resolved.

The utility query sections are implemented by `printConnectionSummary`,
`findWriteCapabilities`, `printTables`, `printColumns`, `printConstraints`,
`printIndexes`, `printFlywayHistory`, and `printApplicationRowCounts` in
[NeonPreflight.java](../tools/NeonPreflight.java). Read-only follow-up should
resolve the table/column visibility discrepancy with `pg_catalog` relation
metadata and verify whether the history table can be read. Record the run
timestamp if it is available. No DDL or DML is needed for those checks.

## Separate process-variable check

A separate PowerShell process used during this follow-up reported that
`DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` were absent. This is not evidence
about the process in which the reported successful run occurred. Variable
values were not read or displayed in this report.

## Focused read-only inventory follow-up

**Status:** Completed with sanitized findings supplied for the restricted-role
inspection. Live migration-history metadata remains inaccessible.

The existing utility was inspected and extended with read-only reporting for
this investigation. It compiled successfully. The focused additions:

- Query `pg_catalog.pg_class` and `pg_catalog.pg_namespace` for all public
  relations with relkind `r`, `p`, `v`, `m`, `f`, or `S`.
- Map relkind values to table/view/materialized-view/foreign-table/sequence
  descriptions.
- Report `has_table_privilege(current_user, c.oid, 'SELECT')`.
- Compare each relation with `information_schema.tables`.
- Locate `public.flyway_schema_history` through `pg_catalog.pg_class`.
- Report its relation type and SELECT privilege.
- Query migration metadata only when that exact relation exists and SELECT is
  permitted.

The utility source explains the earlier inventory inconsistency:

- `printTables()` used `information_schema.tables`, whose rows are visibility
  and privilege dependent.
- `printConstraints()` used `pg_catalog.pg_constraint`, and `printIndexes()`
  used `pg_catalog.pg_indexes`; those catalog views can expose object metadata
  for relations that are not visible through `information_schema.tables` to the
  restricted role.
- The original `printFlywayHistory()` used `information_schema.tables` to find
  schemas, so an earlier result of “table not found” can coexist with catalog
  constraint/index metadata. The utility now checks `pg_class` directly.

### Verified focused findings

| Check | Verified result |
| --- | --- |
| JDBC read-only transaction | Completed successfully |
| Restricted role | `virtusa_preflight_ro` |
| Public application relations | Exist; the supplied inventory finding is that the application tables listed in the earlier catalog evidence are present |
| SELECT visibility among listed application tables | Only `public.disputes` is SELECT-visible to the restricted role |
| `public.flyway_schema_history` existence | EXISTS |
| `public.flyway_schema_history` relation type | Base table, from the earlier catalog evidence and supplied existence finding |
| SELECT permission on Flyway history | DENIED |
| `public.disputes` row count | `3` |
| Migration versions/history | Unknown; inaccessible to this role |
| Migration descriptions/checksums/types/scripts/statuses/installed dates | Unknown; no migration history was retrieved |
| Actual database-inspection timestamp | Not supplied; not invented |

No exact relation-name/relkind/SELECT matrix was included in the supplied
summary. The earlier utility output already identified the public application
names in catalog metadata and the summary now verifies that they exist, but
it does not provide a complete fresh relkind or privilege matrix. These facts
must remain distinguished from verified findings:

- `public.disputes` is the only listed application table for which
  `virtusa_preflight_ro` has SELECT permission.
- `public.flyway_schema_history` exists, but the role is denied SELECT.
- The application tables can exist while being omitted from
  `information_schema.tables` for this role because of privilege visibility.
- The earlier utility's `pg_catalog.pg_constraint` and `pg_catalog.pg_indexes`
  output did not prove SELECT privilege on the underlying relations.
- The earlier utility's information-schema lookup could report no history table
  while catalog metadata proved the relation existed; this was caused by the
  mismatch between privilege-filtered information-schema output and
  pg_catalog relation metadata.

No migration history row, checksum, installed rank, version, or success state
is asserted by this report. No database permission changes or migration
commands were attempted.

## Historical saved snapshot — not the latest successful-run results

The sanitized summary in [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) has no
recorded run timestamp. The following values are retained for context only and
must **not** be treated as freshly verified:

| Check | Historical saved summary |
| --- | --- |
| Database | `neondb` |
| PostgreSQL version | `18.7` |
| Current role | `virtusa_preflight_ro` |
| Current schema | `public` |
| JDBC / transaction read-only | `true` / `true` |
| Write-privilege check | Passed; no detected write capabilities |
| `TEMPORARY` privilege | `true` |
| Public application tables | `public.disputes` only |
| `public.flyway_schema_history` | Not found by the inspected role |
| `public.disputes` row count | `0` |
| `app_users`, `customers`, `roles`, `user_roles`, `status_history` | Not reported |

That snapshot also noted Neon-managed `neon_auth` metadata, which is outside
the application's `public` schema and V1-V4 migrations. Do not modify it.

### Historical `public.disputes` definition

| Column | Historical type | Nullability/default |
| --- | --- | --- |
| `id` | `BIGINT GENERATED ALWAYS AS IDENTITY` | Primary key |
| `reference_no` | `VARCHAR(30)` | `NOT NULL`, unique |
| `customer_name` | `VARCHAR(100)` | `NOT NULL` |
| `transaction_id` | `VARCHAR(50)` | `NOT NULL` |
| `amount` | `NUMERIC(12,2)` | `NOT NULL` |
| `reason` | `VARCHAR(500)` | `NOT NULL` |
| `status` | `VARCHAR(20)` | `NOT NULL`, default `OPEN` |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, default `now()` |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, default `now()` |

The historical summary reported a primary key on `id`, a unique
constraint/index on `reference_no`, a positive-amount check, and a status check
allowing `OPEN`, `UNDER_REVIEW`, `RESOLVED`, and `REJECTED`. It reported no
`customer_id` column or foreign key. Exact check expressions and named index
definitions were not retained.

## Static comparison with local migrations

This combines a local source review with the partial fresh catalog output. The
inventory and history discrepancies mean it still cannot establish
current-database compatibility.

| Migration | Static review |
| --- | --- |
| [V1](../src/main/resources/db/migration/V1__bootstrap_existing_dispute_schema.sql) | `CREATE TABLE IF NOT EXISTS disputes` does not reconcile an already-existing table. `public.disputes` exists and has three rows; do not blindly run V1. |
| [V1.1](../src/main/resources/db/migration/V1_1__reconcile_existing_dispute_schema.sql) | Widens `reference_no` to 64, `customer_name` to 255, `transaction_id` to 128, `amount` to `NUMERIC(19,2)`, `reason` to 2000, and `status` to 32. The fresh `disputes` output already has these widths. The migration has no existence guards; migration-history state is unresolved. |
| [V2](../src/main/resources/db/migration/V2__add_dispute_management_tables.sql) | Creates roles/customers/auth and dispute-management tables and adds dispute relationship columns, foreign keys, and indexes. The fresh catalog metadata evidences many of these objects and all three dispute FKs, but the table inventory is inconsistent and most creation operations are unguarded. Treat V2 as a potential conflict, not a missing migration. |
| [V3](../src/main/resources/db/migration/V3__add_customer_authentication.sql) | Depends on V2's `customers`, `app_users`, and `roles`; adds authentication columns/FK, seeds roles, and creates OTP/reset-token tables and indexes. Catalog metadata evidences these objects, but does not prove V3 ran or validate all column shapes. |
| [V4](../src/main/resources/db/migration/V4__ensure_customer_authentication_schema.sql) | Reconciles authentication tables/columns/keys and seeds roles; overlaps V2/V3 and fills selected null values. Catalog metadata shows overlapping objects/keys. It may fail on nulls, duplicate keys, or orphaned references, and does not modify `disputes`. |

No execution sequence is ready to approve. The earlier conditional proposal
of an explicit Flyway baseline at version 1 followed by V1.1, V2, V3, and V4
must remain on hold: `public.flyway_schema_history` exists, but the restricted
role is denied SELECT and migration metadata is unavailable. Existing V2/V3/V4
objects are present. Do not baseline, run
V1, enable automatic baselining, or execute migrations without explicit
authorization. The backend defaults Flyway to disabled.

## Readiness and next step

**Migration readiness: BLOCKED.** The supplied fresh output verifies the
read-only connection, `public.disputes` definition and three rows, and the
existence of the public application tables in the supplied catalog findings.
The restricted role has SELECT only for `public.disputes` among the listed
application tables. `public.flyway_schema_history` exists, but SELECT is denied,
so migration versions and success statuses remain unknown. The exact database
inspection timestamp was not supplied.

Existing objects make blind V1-V4 execution unsafe, and the three dispute rows
must be preserved. Do not grant permissions, switch roles, run Flyway, or
modify the database. No database change was performed as part of this report
update.
