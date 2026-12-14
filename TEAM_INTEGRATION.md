# Team module integration matrix

## Status

This is a requirements-gap inventory for the six-member allocation, not an
approved integration contract. The active backend implements email/password
authentication, session/CSRF handling, and dispute CRUD, reference lookup, and
status updates. Other module contracts remain incomplete. The V1-V4 migrations
remain unapplied and the Neon schema has not been verified.

The route names below are existing routes where stated. Any additional route
is explicitly marked as a decision required; no new endpoint is being
specified here.

| Module | Required API | Required database tables | Required request/response fields | Current availability | Missing functionality / decisions | Responsible member | Dependencies |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Customer Portal | Existing authentication routes and `POST`/`GET /api/disputes`, detail, and reference lookups. | `disputes`, `customers`, `app_users`, `roles`, and `user_roles` are mapped in the backend; live schema remains unverified. | Create requires `referenceNo`, `transactionId`, `amount`, and `reason`; server derives the customer name/owner. Responses are `CustomerResponse` or `Dispute`. | Registration/login, session/CSRF, customer-scoped list/detail, and create are implemented. No Neon persistence has been verified. | Confirm transaction selection/verification, evidence upload, account recovery/email verification, and whether customers may choose reference numbers. Historical disputes without `customer_id` are not shown to customers. | Member 2 | Members 1 and 5 for data/workflow contract; database migration approval; frontend contract. |
| Analyst Dashboard | Existing list, get by ID/reference, and status `PUT`/`PATCH` routes. | Core dispute/customer/auth tables are mapped; assignment, notes, evidence, and history are not mapped. | Existing dispute fields are returned. Queue filters, pagination, assignment, aggregate counts, and history fields are not specified. | `ANALYST`/`ADMIN` can list/read disputes and update status. | Confirm queue/search filters, sorting/pagination, assignment model, dashboard metrics, and whether analyst actions require audit/history. | Member 3 | Members 1 and 5; approved role/ownership model; dashboard field contract. |
| AI Chatbot | No chatbot API, conversation contract, or tool-calling contract was found. Existing reference lookup might be a building block only after access and data scope are approved. | No chatbot-specific tables are approved. The current `disputes` table exists; any conversation/audit storage needs a separate requirement. | Prompt, conversation ID, response format, permitted dispute fields, and user identity are undecided. | No chatbot endpoint or chatbot persistence is implemented. | Decide whether the chatbot is read-only, which verified sources it may use, whether it may access a customer's dispute, retention/logging requirements, and how it authenticates. Do not send unrestricted dispute data to a chatbot. | Member 4 | Members 1 and 2 for identity/data scope; Member 5 for workflow facts; privacy/security approval. |
| Dispute Workflow | Existing `PUT /api/disputes/{id}/status` and `PATCH /api/disputes/{id}/status`. | `disputes` is mapped. `status_history`, `case_notes`, `evidence`, and `merchant_responses` are only proposed in V2 and are not mapped. | Existing status values: `OPEN`, `UNDER_REVIEW`, `RESOLVED`, `REJECTED`. Status request contains `status`; response is the updated dispute. Actor, reason for transition, timestamps/history, note, and evidence fields are not currently accepted. | Status can be directly set to any enum value; there is no transition graph or history API. | Approve allowed transitions, actor/assignment rules, history requirements, note/evidence lifecycle, merchant response fields, delete/retention behavior, and whether updates need optimistic locking. | Member 5 | Members 1 and 3; approved schema and roles/ownership; audit/retention decision. |
| Reports, SLA, QA & Deployment | No report, SLA, export, or health/operations contract was found. Existing `GET /api/disputes` is the only broad read API. | `disputes` is mapped. `audit_events` is draft-only; no SLA target, due date, pause, escalation, or reporting snapshot schema exists. | Report dimensions, date ranges, SLA clocks, business calendar, breach fields, export formats, and deployment health fields are not specified. | Automated controller/service tests exist. No report/SLA API or deployment-specific configuration is implemented. | Define report metrics and authorization, SLA start/stop/holiday rules, audit requirements, environment/secret handling, deployment target, health checks, and operational acceptance criteria. | Member 6 | Members 1, 3, and 5; schema and reporting definitions; deployment/security approval. |

### Member 5 interim runtime behavior

The existing `POST /api/disputes` continues to use the current creation flow. It
does not perform transaction-eligibility or duplicate-open-dispute checks, and
it does not claim that workflow history was recorded.

The existing `PUT` and `PATCH /api/disputes/{id}/status` endpoints continue to
update status using the current behavior. No transition matrix is enforced, and
no workflow-history record is claimed. Existing session authentication, role
restrictions, and CSRF protection remain in effect.

The new `workflow` classes are scaffolding only and are not registered with or
called by the running application. Transition validation, transaction
eligibility, duplicate-open detection, and persisted history remain pending
team/mentor approval and the required Member 1/2 integration contracts.

## Current shared API contract

Authentication/session routes are `GET /api/auth/csrf`, `POST /api/auth/register`,
`POST /api/auth/login`, `GET /api/auth/session`, and `POST /api/auth/logout`.
All state-changing routes require a CSRF token and browser session cookie.

The eight dispute routes are:

- `POST /api/disputes`
- `GET /api/disputes`
- `GET /api/disputes/{id}`
- `PUT /api/disputes/{id}/status`
- `PATCH /api/disputes/{id}/status`
- `DELETE /api/disputes/{id}`
- `GET /api/disputes/reference/{referenceNo}`
- `GET /api/disputes/search?referenceNo=...`

The create request fields and response shapes are documented in
[API_DOCUMENTATION.md](API_DOCUMENTATION.md) and [openapi.yaml](openapi.yaml).
Customers can access only their own disputes; analysts/admins can read all
disputes and update status; delete is admin-only. See
[API_DOCUMENTATION.md](API_DOCUMENTATION.md) for role and CSRF requirements.

## Cross-member decisions required before integration

1. Agree on each module's endpoint, request/response, pagination, error, and
   versioning contract.
2. Agree on customer and analyst identity, ownership, assignment, and
   authorization rules before exposing dispute data to another client.
3. Approve a canonical relationship for existing string `transaction_id`,
   `customer_name`, and free-text `reason` before any backfill.
4. Approve workflow transitions, actor attribution, history/audit retention,
   and what the dispute delete operation should do when child records exist.
5. Define chatbot data scope and logging/privacy requirements.
6. Define reporting/SLA calculations and deployment requirements.

The database and migration state, including unresolved mapping and delete
behavior, is described in [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md). Security
decisions are tracked separately in [SECURITY_DECISIONS.md](SECURITY_DECISIONS.md).
