# Member 5 Workflow Implementation Blueprint

## Status and scope

**Stage 15 deliverable: planning only.** This blueprint describes a future
integration into the existing backend at `backend/`; it does not create or
recommend a second Spring Boot application. It does not activate the workflow
scaffold, approve business rules, change current APIs, or establish that a
draft migration was applied.

The known baseline is **67 passing test executions** from Stage 11. Existing
dispute statuses are `OPEN`, `UNDER_REVIEW`, `RESOLVED`, and `REJECTED`.
Transaction integration, history/audit persistence, and a mentor-approved
transition policy are not confirmed. Until those dependencies are resolved,
the existing API behavior and session/authorization/CSRF boundaries remain the
compatibility baseline.

### Evidence labels

- **Current** — directly observed behavior or source structure.
- **Scaffold** — a Java interface/class exists but is not registered or wired
  into the running application.
- **Proposed** — a future design option requiring the listed contract or
  approval; it is not an implemented or approved feature.
- **Blocked** — a required contract or approval is missing.

## 1. Existing implementation and boundaries

### Current behavior

- `Dispute` maps the existing dispute entity, stores `transactionId` as a
  string, relates to `Customer`, and initializes status as `OPEN`.
- `DisputeStatus` has the four statuses listed above. Its values do not prove
  that the full lifecycle is approved.
- `DisputeRepository` supports ID/reference lookups, customer-scoped ID and
  reference lookups, and reference-number uniqueness checks. It has no
  duplicate-open query.
- `DisputeService.createDispute` resolves the customer using the authenticated
  email and saves a dispute. It does not look up a transaction or check
  transaction ownership/eligibility. `DisputeRequest` accepts an optional
  `customerName`, but the service uses the name on the authenticated
  customer's profile instead of trusting the submitted value.
- `DisputeService.updateStatus` directly assigns the requested enum and saves
  the dispute. It does not enforce a transition policy or persist history.
- `DisputeController` exposes the existing create, customer/staff read,
  PUT/PATCH status, delete, and reference-search routes. Its status methods do
  not currently pass `Authentication` to the service.
- `SecurityConfig` uses server-side HTTP sessions, CSRF, and route-level roles.
  Existing GET access is CUSTOMER/ANALYST/ADMIN; create is CUSTOMER; PUT/PATCH
  status is ANALYST/ADMIN; delete is ADMIN. Existing route authorization is
  not a workflow transition matrix.
- `GlobalExceptionHandler` maps existing authentication, not-found,
  duplicate-reference, validation, malformed-body, and parameter errors to
  `ProblemDetail` responses.
- Missing/anonymous access is handled by the existing Spring Security filter
  chain before controller invocation. `WorkflowActor.from` also rejects a
  null or unauthenticated `Authentication`; that is a scaffold-level guard,
  not a replacement for the filter chain.

### Workflow scaffold

`DisputeWorkflowService`, `DisputeTransitionPolicy`, `TransactionEligibility`,
`DisputeStatusHistory`, `WorkflowActor`, and several workflow exception classes
exist under `com.virtusa.dispute.workflow`. `DisputeWorkflowService` is
deliberately not a Spring component. Its interfaces have no production
implementations, it is not injected by the controller, and its exception
types are not mapped by `GlobalExceptionHandler`. Treat it as scaffolding,
not active behavior.

## 2. Proposed architecture

### Responsibility and readiness matrix

| Component | Responsibility if approved | Current status | Inputs / collaborators | Contract needed before wiring |
|---|---|---|---|---|
| `DisputeWorkflowService` | Orchestrate dispute creation and status actions in a service transaction. Load the dispute/customer, invoke eligibility and policy checks, persist the change and delegate history/audit writes. Keep controller logic thin. | Scaffold only; inactive. | Existing dispute/customer repositories; `TransactionEligibility`; `DisputeTransitionPolicy`; `DisputeStatusHistory`; possibly an approved audit writer. | Member 1 lookup and ownership contract; Member 2 persistence/transaction contract; mentor-approved business rules; controller/API compatibility decision. |
| `DisputeTransitionPolicy` | Evaluate a requested transition and actor against the approved status graph, permissions, and any approved supervisor/reopening requirements. Reject rather than mutate when policy fails. | Functional interface only. No policy implementation. | Current status, requested status, `WorkflowActor`; possibly an explicit approved action context. | Final statuses, meanings, transition matrix, same-status behavior, role rules, supervisor authority, reopening rules, required reasons/evidence. |
| `TransactionEligibility` | Integrate the approved transaction lookup facts and eligibility criteria; report missing, unavailable, ownership-mismatch, and ineligible outcomes distinctly where the confirmed contract requires. | Functional interface only; no transaction lookup implementation. | Dispute request and authenticated actor today; the final interface may need a canonical transaction reference/customer identity. | Member 1 transaction lookup, identifier/ownership/date fields and failure contract; mentor/team eligibility policy. |
| `DisputeStatusHistory` | Record dispute creation/status changes through Member 2's established persistence owner. Do not duplicate entities, repositories, or tables. | Interface only. | Saved dispute, previous/new status, actor; final reason/comment only if approved and supported. | Member 2 entity/repository/writer, verified schema, required fields, actor mapping, retention/read rules, atomicity; mentor-approved audit/history scope. |
| `WorkflowActor` | Carry trusted identity and authorities derived from Spring Security's authenticated principal; never accept actor or roles from request JSON. | Record/factory exists and has unit tests. | `Authentication` supplied by the controller or an established security-context boundary. | Confirm email canonicalization and Member 2 user-ID resolution for persistence. The current record does not resolve a database user ID. |
| Workflow exceptions | Represent invalid transition, forbidden workflow action, ineligible transaction, duplicate-open dispute, and other confirmed failures. Translate them to stable public errors only after agreement. | Exception classes exist; mappings are not wired. | Workflow service/policy/adapters throw typed exceptions; controller advice maps only approved public contracts. | Approved status/body per failure; avoid leaking transaction/dispute data across customer boundaries. |

### Orchestration and transaction boundary

Proposed future status-action flow:

1. The existing authenticated request passes the existing Spring Security
   filter chain, route authorization, session authentication, and CSRF checks.
2. The controller reads the request fields and derives `WorkflowActor` from
   the trusted `Authentication`; it must not accept email, roles, or actor ID
   from the request body.
3. `DisputeWorkflowService` loads the dispute. For customer-facing operations,
   it uses the customer-scoped repository lookup; staff access follows the
   approved actor/action authorization.
4. The service calls `DisputeTransitionPolicy` with current/requested status
   and actor. The policy rejects disallowed transitions before mutation.
5. For creation, the service calls `TransactionEligibility` using the
   confirmed Member 1 contract. It does not infer a posting date or owner from
   draft SQL.
6. After approved checks pass, the service changes/saves the dispute and asks
   the approved history/audit persistence owner to record the corresponding
   event.
7. Status and required history/audit writes must share a confirmed transaction
   manager and transaction boundary. If a required history write fails, the
   agreed behavior must be failure with rollback of the status update. This is
   a desired integrity contract, not verified current behavior.
8. The controller returns the approved response shape. Typed errors are mapped
   through the existing `ProblemDetail` convention only after status codes
   and public details are agreed.

The existing service is already `@Transactional`, and the scaffold has a
class-level `@Transactional`, but the scaffold is not registered. An
annotation alone does not establish atomicity; the actual history writer,
repository, transaction manager, exception propagation, and database behavior
must be verified together.

### Exception handling plan

The workflow exception classes currently include `WorkflowException`,
`InvalidDisputeTransitionException`, `WorkflowActionForbiddenException`,
`TransactionNotEligibleException`, and `DuplicateOpenDisputeException`.
`DisputeNotFoundException`, `DuplicateReferenceException`, `AuthException`,
and `GlobalExceptionHandler` already exist in the active application.

Future steps, after contract approval:

- Keep validation errors consistent with current 400 `ProblemDetail` output.
- Reuse existing not-found and duplicate-reference behavior where semantically
  identical.
- Agree separately on errors for invalid transition, forbidden workflow
  action, missing/unavailable transaction, ownership mismatch,
  ineligibility, duplicate-open dispute, and persistence failure.
- Do not translate every failure into a generic success-shaped response or
  swallow persistence exceptions.
- Preserve existing authentication, authorization, CSRF, and error response
  behavior for current clients unless an API change is explicitly approved.

No HTTP mapping is approved by this blueprint.

## 3. API integration design

The following describes the existing contract and possible future
compatibility-preserving designs. **Anything marked provisional is a design
question, not a proposed implementation commitment.** No route or DTO changes
are authorized by this document.

### Existing routes and payloads

| Operation | Existing endpoint | Existing request/response | Existing access boundary |
|---|---|---|---|
| Create dispute | `POST /api/disputes` | `DisputeRequest`: `referenceNo`, optional `customerName`, `transactionId`, `amount`, `reason`; successful response is the `Dispute` object with 201. Server derives customer identity/name from authenticated session flow. | CUSTOMER; session and CSRF protections remain active. |
| Replace status | `PUT /api/disputes/{id}/status` | `DisputeStatusRequest`: `{ "status": "<DisputeStatus>" }`; successful response is `Dispute` with 200. | ANALYST or ADMIN by current route rules, with CSRF. |
| Partially update status | `PATCH /api/disputes/{id}/status` | Same current status request and response as PUT. | ANALYST or ADMIN by current route rules, with CSRF. |
| Read dispute | `GET /api/disputes/{id}` | Returns current `Dispute`; customer-scoped lookup for customers, staff lookup for analyst/admin. | CUSTOMER/ANALYST/ADMIN; customer ownership enforced by scoped service lookup. |
| Read by reference | `GET /api/disputes/reference/{referenceNo}` and `GET /api/disputes/search?referenceNo=...` | Returns current `Dispute`; customer-scoped lookup for customers, staff lookup for analyst/admin. | CUSTOMER/ANALYST/ADMIN; customer ownership enforced by scoped service lookup. |

### Provisional request/response design questions

| Use case | Endpoint/method | Provisional contract shape | Validation and errors | Authorization | Status |
|---|---|---|---|---|---|
| Create a dispute | Existing `POST /api/disputes` | Preserve existing required fields and current `Dispute` response unless a cross-member API review approves a change. Whether `referenceNo` remains client-supplied or is generated by a service is unresolved. | Existing validation: nonblank reference, transaction ID and reason; amount positive and bounded; current duplicate reference maps to conflict. Transaction missing/ownership/eligibility errors are not yet contracted. | CUSTOMER, session, CSRF. Derive owner from authentication; ignore untrusted identity fields. | Existing contract implemented; changes blocked pending Member 1/API coordination and rule approval. |
| Update dispute status | Existing PUT/PATCH `/api/disputes/{id}/status` | Current request `{ "status": "..." }`. **Provisional extension only:** optional `reason` or `comment` could be considered if rejection/closure rules require one and persistence supports it. Do not add now. Response may remain the existing `Dispute`; any action/history metadata is unapproved. | Current status enum validation and not-found handling exist. Invalid transition, role/action denial, same-status, reason validation, and history persistence errors need approved mappings. | Preserve ANALYST/ADMIN route authorization, session and CSRF; finer-grained permissions must be approved and must not weaken route security. | Behavior change blocked on mentor/team policy and Member 2 history contract. |
| Record rejection or closure reason | No separate route currently | **Provisional:** add an optional/required reason field to the status action only if approved. No final field name, allowed values, length, or required statuses are established. A separate command endpoint is another option requiring team/API approval. | Validation rules and error responses must follow approved policy and storage contract. Current `Dispute` has free-text `reason` for the dispute itself; do not reuse it for action reasons without explicit approval. | Exact actor roles per action are pending. Existing route security and CSRF remain. | Blocked: reason semantics, API compatibility, and persistence are unconfirmed. |
| Record workflow history | No history route or active writer currently exists | **Provisional read option:** `GET /api/disputes/{id}/history`; response might contain approved event ID/time/action/from/to/actor/reason fields. These fields and this route are examples for contract review only. No client should be told a history is available today. | Not-found and unauthorized behavior must avoid revealing another customer's case. History persistence/write failure behavior and public errors are unapproved. | Customers only their own history; staff scope per approved role policy. Exact rules and CSRF/read behavior require review; GET is not a write. | Blocked on Member 2 persistence, Member 3 portal contract, and mentor/team history/access approval. |
| Retrieve customer-visible case status | Existing `GET /api/disputes/{id}`, list and reference routes already return the `Dispute`, including current `status`. | Compatibility-first option is to keep returning current status within existing `Dispute` response. A narrower status DTO, status timeline, SLA/credit fields, or new endpoint is **provisional** and requires Member 3/API agreement. | Do not expose internal notes, audit details, analyst/supervisor-only data, or another customer's data. Error response should preserve existing not-found privacy behavior. | Customer-scoped access already exists for list/detail/reference lookups; preserve it. | Existing current status read is implemented; any new tracking fields/endpoint are blocked by contract and data availability. |

### Provisional error catalog

| Condition | Existing or candidate response | Approval status |
|---|---|---|
| Invalid request shape/status value | Existing 400 `ProblemDetail` with sanitized validation detail. | Existing behavior. |
| Unauthenticated or missing/invalid authorization | Existing Spring Security behavior; current security tests assert forbidden outcomes in the test setup. Do not assume a new mapping. | Existing route boundary; preserve. |
| Missing CSRF token for a write | Existing CSRF rejection; current tests cover PATCH/DELETE, and create flow. | Existing behavior; preserve. |
| Dispute not found | Existing 404 `ProblemDetail`. | Existing behavior; preserve. |
| Duplicate reference number | Existing 409 `ProblemDetail`. | Existing behavior; preserve. |
| Invalid transition / workflow action forbidden | Candidate 409 or 403; exact status and body are not chosen here. | Provisional; mentor/team/API approval required. |
| Transaction missing, unavailable, ownership mismatch, or ineligible | Candidate 404/409/422/5xx distinctions must be defined against Member 1's actual contract and approved policy. | Blocked; do not merge distinct failures or expose cross-customer data. |
| Duplicate-open dispute | Candidate conflict response; body/linking behavior must not reveal another customer's case. | Blocked; duplicate semantics and API response need approval. |
| History/audit write failure | Must not report successful transition if approved atomic persistence failed. Exact public status/body and retry policy remain open. | Blocked on Member 2 transaction contract and public API decision. |

## 4. Business rule integration points

No values, statuses, transitions, thresholds, or expected outcomes below are
approved by this blueprint.

| Rule | Proposed component / boundary | Required input | Required dependency | Approval needed | Current status |
|---|---|---|---|---|---|
| 120-day transaction eligibility | `TransactionEligibility` adapter/policy boundary | Authoritative posting date, request time/clock, canonical transaction | Member 1 transaction facts and failure contract | Mentor/team must confirm whether rule applies, boundary inclusivity, exceptions, timezone and clock semantics | BLOCKED |
| Customer transaction ownership | Transaction lookup/eligibility adapter before create | Authenticated customer identity and authoritative transaction owner | Member 1 ownership mapping; existing `CustomerRepository` identity path | Team approval of required mismatch handling and privacy-safe response | BLOCKED |
| Duplicate-open dispute detection | Workflow service plus approved `DisputeRepository` query/constraint owner | Approved duplicate identity, customer scope, approved open-status set | Member 1 canonical transaction ID; Member 2 persistence/race-safety contract | Mentor/team definition of duplicate, open statuses, resubmission and response | BLOCKED |
| Allowed status transitions | `DisputeTransitionPolicy` | Current status, requested status, action context | `Dispute` plus authenticated actor | Mentor/team complete status definitions, matrix and same-status rule | BLOCKED |
| Role-based transition authorization | `DisputeTransitionPolicy`, while retaining route-level Spring Security | Trusted `WorkflowActor` authorities and transition/action | Existing Spring Security principal; approved role names | Mentor/team role per transition; no weakening of `SecurityConfig` | BLOCKED |
| Supervisor reopening approval | Transition policy plus approved approval record/action | Prior state, requested state, supervisor identity, required reason/evidence | Member 4 analyst/supervisor flow; Member 2 history/audit storage | Mentor/team reopening eligibility, supervisor authority, evidence and admin equivalence | BLOCKED |
| Provisional credit and reversal | Separate approved workflow/payment boundary; not an implicit status side effect | Approved eligibility, decision, credit/reversal facts | Member 1 transaction/payment capability if any; Member 2 persistence | Mentor/team scope (real/simulated/out-of-scope), eligibility, authority, timing and reversal | BLOCKED |
| SLA deadlines and alerts | Member 6 SLA/reporting service or agreed shared boundary | Clock start, due date/calendar, pause/escalation state | Member 6 SLA contract; approved notification service/storage | Mentor/team SLA definition, thresholds, recipients and escalation | BLOCKED |
| Merchant response tracking | Member 3 analyst workflow/API plus approved persistence owner | Merchant response fields, received time, associated dispute | Member 2 verified persistence; Member 3 analyst UI/API | Team approval for fields, lifecycle, status effects, access and retention | BLOCKED |
| Chargeback tracking | Approved workflow stage model and integration boundary | Approved stage, evidence, external reference and timestamps | Member 1 external/backend contract if applicable; Member 2 storage | Mentor/team stage list, required data and progression rules | BLOCKED |
| Write-off approval | Approved action in workflow policy | Amount/currency, requestor, approver, reason | Member 2 history/audit; potentially Member 1 financial operation | Mentor/team exact limit, currency semantics, approver and workflow | BLOCKED |
| Audit and status history | Member 2's established writer, coordinated by workflow service | Approved event, old/new status, actor/time, reason if required | Member 2 entity/repository/service and shared transaction manager | Mentor/team event scope, required fields, access and retention | BLOCKED |

## 5. Test architecture

The test strategy extends the existing Maven/JUnit/Mockito/MockMvc setup. No
tests are added in Stage 15. The canonical regression command remains
`.\mvnw.cmd test` from the backend directory. The recorded baseline is **67
passed, 0 failed, 0 errors, 0 skipped**; new approved tests must run through
that command and preserve existing portal/security behavior.

### Unit and service-level tests

| Scenario | Test boundary | Readiness | Notes |
|---|---|---|---|
| Valid transition delegates the approved policy and records the result | `DisputeWorkflowService` with mocked repository, policy, and history | BLOCKED until policy/history contracts are approved; test structure can be prepared | Assert ordering and actor forwarding only after expected call contract is fixed. |
| Invalid transition rejects before repository mutation | Policy unit test and service orchestration test | BLOCKED — approval | Expected transition matrix must come from mentor/team. |
| Same-status update | Policy unit test | BLOCKED — approval | Do not assume accepted/no-op/rejected. |
| Unauthorized actor | Policy test using trusted `WorkflowActor` | BLOCKED — approval | Existing route role checks do not determine role permissions per transition. |
| Missing actor | `WorkflowActor`/service guard unit test | PARTIALLY READY | Existing actor tests reject unauthenticated authentication and enforce immutable authorities. Missing/null behavior can be tested only against current constructor/factory contracts. |
| Eligibility success, missing transaction, unavailable lookup, ownership mismatch, ineligible transaction | Workflow service with mocked `TransactionEligibility`, plus adapter contract tests | BLOCKED — Member 1 and approval | Keep distinct outcomes from the confirmed adapter contract; do not assert unapproved eligibility result. |
| Duplicate-open detection short-circuits save | Workflow service/repository unit test | BLOCKED — approval and Member 1/2 | Requires duplicate key/status definition and repository mechanism. |

### Persistence/integration tests

| Scenario | Required test setup | Readiness | Acceptance evidence |
|---|---|---|---|
| Status and history commit together | Disposable test PostgreSQL and actual approved repositories/writer | BLOCKED — Member 2 | Read back both status and history after commit; test uses no shared/production database. |
| History failure rolls back status | Force a real persistence failure inside the shared transaction, then read both records | BLOCKED — Member 2 | Status remains at original value and no partial history event remains, per approved atomicity contract. |
| Actor ID comes from authenticated identity | Integration with actual actor resolver and persistence | BLOCKED — Member 2 | Saved actor ID maps to the identity derived from server `Authentication`; request JSON cannot override it. |
| Duplicate-open protection under concurrent requests | Disposable PostgreSQL, concurrent requests/transactions, approved uniqueness/locking approach | BLOCKED — Member 2 and approval | At most the approved number of matching open cases persists; expected count depends on the approved duplicate rule. |

Do not treat Mockito interaction tests as proof of persistence, database
constraints, concurrency safety, or rollback. The current project documents
that draft migrations are not an execution plan and the preflight cannot read
Flyway history. Any later database test must use isolated, approved test
infrastructure, not Neon or production data.

### API and security tests

| Scenario | Test boundary | Readiness | Compatibility requirement |
|---|---|---|---|
| Customer cannot update status | `DisputeSecurityTest` / MockMvc | READY as current behavior; existing coverage should be retained, not duplicated | CUSTOMER status write remains forbidden. |
| Unauthorized role is rejected | MockMvc + security filter chain | READY for current route-level rules; transition-specific matrix remains blocked | Preserve existing 401/403 behavior as actually configured and tested. |
| CSRF remains enforced on writes | MockMvc + CSRF test helpers | READY as current behavior | Test missing token rejection and valid-token path; never disable CSRF to simplify workflow. |
| Customer cannot access another customer's dispute | Existing customer-scoped service/repository behavior | READY for current service lookup tests; database-level integration remains separate | Non-owned ID/reference remains not found through scoped lookup; do not leak cross-customer existence. |
| Closed cases are read-only | MockMvc/service | BLOCKED — approval | No `CLOSED` status exists currently; test only after terminal-state and action rules are approved. |
| Actor is forwarded from session principal | Controller + workflow service boundary | BLOCKED until controller/service integration is approved | Never accept actor identity from JSON or a client-supplied user ID. |
| Existing create/status response shapes remain compatible | `DisputeControllerTest` | READY as regression testing; new assertions only where needed | Keep current create and PUT/PATCH contracts unless separately approved. |

### Test environment and evidence plan

- **Application type:** Spring MVC JSON REST API; no rendered HTML is part of
  the current backend API surface.
- **Unit/API tier:** Existing JUnit 5, Mockito, and MockMvc. Use synthetic
  `*.example.test` identities and transaction/reference values.
- **Database tier:** Prefer isolated PostgreSQL integration testing for
  persistence, uniqueness, concurrency, and transaction rollback after Member
  2 confirms the schema contract. The existing baseline suite is
  database-independent and does not prove live database behavior.
- **Docker/Node/browser tier:** No browser test is required to validate this
  backend JSON workflow contract by itself. If a customer/analyst UI flow is
  included in future acceptance scope, coordinate with the frontend owner and
  select browser testing separately. Lack of Docker must not be used as a
  reason to skip a separately approved browser tier.
- **No external transaction calls in unit tests:** Mock the confirmed adapter
  boundary; test adapter behavior with controlled contract fixtures, not a
  live Member 1 service.
- **Test data:** Seed synthetic users, customers, disputes, and transaction
  fixtures. Isolate records with unique IDs; rollback/clean up. Never rely on
  existing database records.
- **Acceptance:** Canonical Maven command exits 0; existing tests remain
  green; new tests assert only approved behavior; any database-specific
  acceptance uses actual PostgreSQL and read-back evidence.

## 6. Cross-member dependency matrix

| Member | Required information | Expected interface/evidence | Current status | Independent preparation |
|---|---|---|---|---|
| Member 1 — backend/transaction integration | Transaction entity/repository or service owner; lookup method/API; canonical ID; owner mapping; authoritative posting date; missing/unavailable behavior; reference generation responsibility. | Reusable Java method/API contract, field definitions, typed error outcomes, and source reference. Exact method signature remains to be supplied by Member 1. | BLOCKED; no confirmed transaction contract. Catalog evidence is not an API or Java integration. | Prepare adapter questions, contract-test harness outline, and preserve the current `DisputeRequest`/reference behavior. |
| Member 2 — database/data layer | Actual deployed relationship/schema; verified migration history; status-history/audit owner; exact fields; email-to-user-ID mapping; shared transaction/rollback behavior; duplicate-open race protection. | Existing entity/repository/writer owner, authorized schema/history evidence, transaction manager contract, and any separately approved migration plan. Do not create duplicates. | BLOCKED; some catalog metadata exists, but Flyway history is inaccessible and Java writers are absent. | Design test scenarios and map existing app-user lookup without binding to it as the final actor contract. |
| Member 3 — customer portal/tracking | Customer-visible status fields, history visibility, route/response expectations, privacy and backward compatibility. | Reviewed frontend/API contract for current customer list/detail/reference use and any future status/history view. | PARTIALLY READY; current status is already returned in `Dispute`, but richer tracking/history is not contracted. | Document existing response shape and prepare compatibility checklist; do not invent customer-visible SLA/history fields. |
| Member 4 — analyst/supervisor actions | Analyst action flow, supervisor identity/authority, evidence/reason capture, assignment and reopening interactions. | Approved analyst/supervisor use cases and identity/role contract that aligns with Spring Security roles. | BLOCKED for workflow action rules; existing analyst/admin status routes only are known. | Prepare route and actor-boundary review; preserve existing role/CSRF rules pending approval. |
| Member 6 — test/SLA coordination | SLA clocks, business calendar, warning/escalation/notification semantics, test environment and regression ownership. | Approved test acceptance matrix and SLA contract; agreed shared test fixtures and evidence format. | PARTIALLY READY for regression planning; SLA specifics are pending. | Maintain 67-test baseline and identify current API/security tests without asserting new SLA behavior. |
| Mentor/project guide / team | Status list/meanings, transition/role matrix, duplicate rules, eligibility, provisional credit, SLA, reasons, chargeback/write-off, audit/history requirements. | Explicit decision record or written approval with scope, rule values, responsible owner and effective version. | BLOCKED; no approval found in Stage 14. | Send the Stage 14 follow-up request and record responses verbatim/source-linked before implementation. |

## 7. Safe future implementation sequence

Every step below is conditional. Do not advance to a code step merely because a
draft file or interface exists.

| Step | Objective and prerequisites | Expected scope | Acceptance criteria |
|---:|---|---|---|
| 1. Confirm teammate and mentor contracts | Obtain Member 1/2 technical responses and explicit mentor/team decisions for all in-scope rules. | Update agreed contracts/tracker; settle owners, inputs, outputs, failure semantics and non-goals. | Every implemented rule has a source/approval; unresolved items remain excluded and named. |
| 2. Verify deployed schema and migration history | Member 2/database owner performs authorized read-only verification and documents actual schema/version history. Do not run a migration as a probe. | Confirm tables/columns/constraints, history access, data preservation, and approved schema owner. | Schema and migration state are backed by accessible evidence; no conflicting migration assumption remains; migration execution, if any, has separate authorization. |
| 3. Finalize workflow status and transition policy | Mentor/team approves status definitions, complete transition graph, roles, same-status behavior, reopening, terminal states, and required reasons. | Define policy table and exception semantics before code. | A complete testable matrix is signed off; current portal/API impacts are reviewed. |
| 4. Integrate transaction lookup and eligibility | Member 1 supplies lookup/ownership/date/error contract; mentor/team approves eligibility criteria. | Implement/reuse one adapter; do not add duplicate transaction entities/repositories. Keep rule-specific date/time logic injectable/testable. | Missing/unavailable/mismatch/ineligible outcomes map to agreed typed results; only approved facts drive decision; customer ownership is based on trusted identity. |
| 5. Implement duplicate-open protection | Mentor/team defines identity/open states/resubmission; Member 1 confirms canonical transaction identity; Member 2 approves race-safe persistence. | Implement query plus database protection/locking only as approved. Do not modify schema without separate approval. | Sequential and concurrent tests meet the exact approved duplicate rule and avoid cross-customer disclosure. |
| 6. Implement authenticated actor handling | Confirm principal/email canonicalization and, if needed, Member 2 user-ID mapping. | Pass `WorkflowActor` from server Authentication; resolve persisted identity through the approved owner. | No request-supplied actor/role can affect authorization or audit identity; missing mapping has explicit failure behavior. |
| 7. Implement status transition validation | Use approved policy and role contracts while preserving SecurityConfig route guards. | Wire controller calls through workflow service and policy only after the API change is approved. | Approved valid/invalid/same-status/reopen cases pass unit and security tests; existing portal responses remain compatible. |
| 8. Persist status history and audit atomically | Member 2 confirms existing writers/schema/transaction manager; mentor/team approves event fields and retention. | Reuse existing persistence owner; status/history/required audit writes share transaction. Do not add tables or entities ad hoc. | Real PostgreSQL integration tests prove commit and rollback behavior; actor/time/fields verified by read-back. |
| 9. Integrate API error responses | All typed failures and public response contracts are approved. | Add narrow `ProblemDetail` mappings in existing advice; maintain existing error conventions. | Error codes/details are stable, sanitized, non-leaking, and tested; legacy errors remain unchanged. |
| 10. Add approved business rules | Separate approvals and dependencies exist for provisional credit, SLA, merchant/chargeback, write-off, and closure/rejection reasons. | Add only in-scope modules via their responsible owners and contracts. | Every rule has an owner, positive/negative/boundary tests, history/audit behavior, and no placeholder/no-op success. |
| 11. Run unit, integration, security and regression tests | All code is integrated and isolated test infrastructure is approved. | Run focused tests plus `.\mvnw.cmd test`; run PostgreSQL integration/concurrency tests in disposable DB. | Exit code 0; zero new regressions; test counts and evidence recorded; database test isolation confirmed. |
| 12. Validate customer and analyst portal compatibility | Member 3/4 review applicable UI/API changes; regression suite and auth flows are available. | Verify create/list/detail/reference/status views and role-specific analyst actions against final response contracts. | Existing customer/analyst journeys still work; session, authorization, CSRF, status visibility, and privacy boundaries pass. |

## 8. Risks and unresolved decisions

1. **Business-rule invention:** Existing enum values, suggestions in a problem
   summary, and draft tables are not approval. Do not encode assumed
   transitions, an eligibility window, credit rules, SLA thresholds, or
   duplicate semantics.
2. **Migration ambiguity:** Stage 14 records an old handover saying migrations
   were not applied and a later preflight with catalog objects resembling
   draft schema, while Flyway history is inaccessible. Relation existence
   cannot resolve which migration ran or whether the full schema matches.
3. **API compatibility:** Current create requires a reference number and
   current status update accepts only a status. Adding server-generated
   references, action reasons, history responses, or customer status DTOs
   could break the frontend/client contract.
4. **Authentication/authorization:** Actor identity must come from the server
   session principal. Keep session authentication, existing route role
   checks, and CSRF. A future transition policy may refine actions but must not
   replace the filter-chain boundary.
5. **Customer privacy:** Customer-scoped lookups must remain scoped for ID,
   reference, and any history/status route. Duplicate detection must not
   disclose another customer's dispute.
6. **Persistence atomicity:** `@Transactional` on an inactive scaffold does
   not prove history rollback. Use the approved repository/writer and a real
   database test.
7. **Race conditions:** An application-level duplicate existence check alone
   can race. Database-level protection is blocked until duplicate semantics
   and schema ownership are established.
8. **Actor attribution:** `AppUserRepository.findByEmailIgnoreCase` exists,
   but no contract confirms it as the history/audit identity resolver.
9. **Testing limits:** The 67-test baseline is database-independent. It does
   not verify live Neon, transaction-history persistence, concurrency, or
   rollback. Preserve it; do not use Neon for tests.
10. **Scope ownership:** SLA/reporting is Member 6's responsibility;
    customer status UI is Member 3's; analyst/supervisor action flows need
    Member 4 coordination. Member 5 should implement only agreed workflow
    service boundaries.

## 9. Readiness assessment

| Classification | Work |
|---|---|
| **READY** | No functional workflow implementation is fully ready under the rule that all necessary technical contracts and business approvals must exist. Current documented behavior and the 67-test baseline can be used as regression constraints. |
| **PARTIALLY READY** | Review/maintain inactive scaffold; refine contract questions; prepare test fixtures and compatibility checks; preserve `WorkflowActor`'s current authenticated-principal behavior; document current endpoint/security behavior. These activities do not activate business logic. |
| **BLOCKED — Member 1** | Transaction lookup/API, ownership check, authoritative posting date, eligibility adapter outcomes, and reference-number generation ownership. |
| **BLOCKED — Member 2** | Complete deployed schema/migration confirmation, history/audit writers and fields, actor ID mapping, atomicity, and duplicate-open persistence protection. |
| **BLOCKED — mentor/team approval** | Status meanings/transitions/roles, supervisor/reopening, duplicate semantics, 120-day interpretation, provisional credit, SLA/escalation, rejection/closure, merchant/chargeback stages, write-off limit, audit/history scope. |
| **BLOCKED — cross-member/API review** | New fields/routes/responses for reasons, history, customer status tracking, and any behavior that changes the existing portals. |

## 10. Files and evidence reviewed

### Documentation

- [MEMBER5_INTEGRATION_CONTRACT.md](./MEMBER5_INTEGRATION_CONTRACT.md)
- [MEMBER5_CONTRACT_RESPONSE_TRACKER.md](./MEMBER5_CONTRACT_RESPONSE_TRACKER.md) (including Stage 14)
- [MEMBER5_TEST_READINESS.md](./MEMBER5_TEST_READINESS.md)
- [TEAM_INTEGRATION.md](./TEAM_INTEGRATION.md)
- [DATABASE_SCHEMA.md](./DATABASE_SCHEMA.md)
- [MEMBER_1_HANDOVER.md](./MEMBER_1_HANDOVER.md)
- [NEON_FRESH_PREFLIGHT.md](./NEON_FRESH_PREFLIGHT.md)
- [API_GAP_ANALYSIS.md](../../docs/API_GAP_ANALYSIS.md)
- [INTEGRATION_STATUS.md](../../docs/INTEGRATION_STATUS.md)
- [MEMBER_TASK_STATUS.md](../../docs/MEMBER_TASK_STATUS.md)

### Source and tests

- [Dispute.java](../src/main/java/com/virtusa/dispute/entity/Dispute.java)
- [DisputeStatus.java](../src/main/java/com/virtusa/dispute/entity/DisputeStatus.java)
- [DisputeRepository.java](../src/main/java/com/virtusa/dispute/repository/DisputeRepository.java)
- [DisputeService.java](../src/main/java/com/virtusa/dispute/service/DisputeService.java)
- [DisputeController.java](../src/main/java/com/virtusa/dispute/controller/DisputeController.java)
- [GlobalExceptionHandler.java](../src/main/java/com/virtusa/dispute/exception/GlobalExceptionHandler.java)
- [SecurityConfig.java](../src/main/java/com/virtusa/dispute/auth/security/SecurityConfig.java)
- [AppUser.java](../src/main/java/com/virtusa/dispute/auth/entity/AppUser.java)
- [AppUserRepository.java](../src/main/java/com/virtusa/dispute/auth/repository/AppUserRepository.java)
- [DisputeRequest.java](../src/main/java/com/virtusa/dispute/dto/DisputeRequest.java)
- [DisputeStatusRequest.java](../src/main/java/com/virtusa/dispute/dto/DisputeStatusRequest.java)
- [DisputeWorkflowService.java](../src/main/java/com/virtusa/dispute/workflow/DisputeWorkflowService.java)
- [DisputeTransitionPolicy.java](../src/main/java/com/virtusa/dispute/workflow/DisputeTransitionPolicy.java)
- [TransactionEligibility.java](../src/main/java/com/virtusa/dispute/workflow/TransactionEligibility.java)
- [DisputeStatusHistory.java](../src/main/java/com/virtusa/dispute/workflow/DisputeStatusHistory.java)
- [WorkflowActor.java](../src/main/java/com/virtusa/dispute/workflow/WorkflowActor.java)
- Workflow exception classes in [workflow/exception/](../src/main/java/com/virtusa/dispute/workflow/exception/)
- [DisputeServiceTest.java](../src/test/java/com/virtusa/dispute/service/DisputeServiceTest.java)
- [DisputeControllerTest.java](../src/test/java/com/virtusa/dispute/controller/DisputeControllerTest.java)
- [DisputeSecurityTest.java](../src/test/java/com/virtusa/dispute/security/DisputeSecurityTest.java)
- [WorkflowActorTest.java](../src/test/java/com/virtusa/dispute/workflow/WorkflowActorTest.java)

## Final status

This blueprint is a planning artifact only. It does not imply Member 1/2
contracts or mentor approvals exist, and it does not say the workflow is
implemented. Independent documentation and test preparation can continue;
functional workflow work remains blocked pending the contracts and decisions
listed above. No Java source, tests, dependencies, API implementation,
security configuration, schema, or migration changes are part of Stage 15.

## Stage 16 – Blueprint Technical Review

### Review result

The Stage 15 architecture accurately describes the active backend as a
Spring MVC REST API inside the existing `backend/` application. The workflow
service is deliberately inactive; no new Spring component or route is
required merely to complete this review. The status enum, service, controller,
security chain, exception advice, repository, and tests were compared with the
blueprint and the Member 5 integration documents.

| Review area | Finding | Correction / design constraint |
|---|---|---|
| Architecture accuracy | `DisputeService.updateStatus` directly sets the status and saves. `DisputeWorkflowService` is not a Spring bean and its collaborators are interfaces without production implementations. | Keep every future workflow behavior labeled Proposed/Blocked until approved dependencies exist; do not describe scaffold methods as active. |
| Component ownership | Current controller delegates to `DisputeService`; security authorization is enforced in `SecurityConfig`; customer-scoped lookup exists for customer detail and reference routes. | A future workflow service may orchestrate approved checks, but it does not replace repository ownership, route security, or customer-scoped lookup. |
| Create request compatibility | Existing `DisputeRequest` accepts `referenceNo`, optional `customerName`, `transactionId`, `amount`, and `reason`. The service derives the customer name from the authenticated customer's record; it does not use submitted `customerName`. | Preserve current request/response behavior unless separately reviewed. Do not describe client-supplied `customerName` as authoritative. |
| Status API compatibility | PUT and PATCH accept `DisputeStatusRequest` containing `status` and return `Dispute`. The controller currently does not forward `Authentication` to `DisputeService.updateStatus`. | Actor forwarding requires a deliberate controller/service integration change after approval. Keep both routes and response format unless a versioned/approved API decision says otherwise. |
| Authentication and actor identity | Session-backed security, route roles, and CSRF remain active. `WorkflowActor.from` derives email/authorities from authenticated `Authentication`; it is not wired to the routes. | Do not accept actor identity from JSON. Preserve existing filter-chain protection; the actor factory guard is additional service-boundary validation only. |
| Transaction/history atomicity | The active service is `@Transactional`; the inactive scaffold is also annotated, but there is no history writer to test. | A shared annotation alone does not demonstrate atomicity. Member 2 must confirm the writer, transaction manager, and rollback behavior; require real persistence evidence before claiming it. |
| Error handling | Existing `GlobalExceptionHandler` maps known current exceptions. Workflow exception classes are not mapped. | Add workflow-specific `ProblemDetail` mappings only after public status/body contracts are approved. Do not silently map all workflow exceptions to a guessed response. |
| Portal compatibility | Current customer-scoped reads and analyst/admin status routes exist; customer and analyst clients depend on current shapes. | Preserve scoped lookups, current DTOs/routes, session auth, role checks and CSRF. Any history/status-detail surface requires Member 3/4 contract review. |
| Unsupported assumptions | Preflight relation names do not prove accessible schema, migration versions, Java mappings, or writer contracts. Problem-summary topics do not prove approval. | Maintain Stage 14's conflict and approval classifications; no API field, transition, eligibility value or deployed migration is inferred. |

### Stage 16 conclusion

No source or runtime changes are needed to correct the design. This review
adds the `customerName` derivation and authentication-boundary distinctions
above. The architecture remains a proposal contingent on Member 1/2 contracts
and mentor/team decisions.

## Stage 17 – Test and Integration Preparation

The cases below specify test intent only. They are not test code and do not
authorize assumptions about unapproved business rules. “Expected result” is
conditional where approval is missing; do not write an assertion until the
decision is recorded. Use JUnit/Mockito for service/policy tests, MockMvc with
the current Spring Security chain for API/security tests, and an isolated
PostgreSQL database for real persistence guarantees after Member 2 confirms
the schema. Never use Neon/shared data as a test database.

### A. Workflow test specifications

| Scenario | Expected result | Mock/database setup | Required contract/approval | Readiness |
|---|---|---|---|---|
| Valid transition | Approved transition is accepted; requested state is saved; policy receives current/requested state and authenticated actor; required history is delegated. | Unit: mocked repository, approved policy, history writer. | Mentor/team transition matrix and Member 2 history semantics. | BLOCKED for behavior; test structure can be prepared. |
| Invalid transition | Rejected before persistence; no status save/history write. | Unit: policy returns/throws approved invalid-transition outcome; verify no save. | Mentor/team matrix and error contract. | BLOCKED — approval. |
| Same-status update | Result must match explicit rule: reject, no-op, or record action; no default assumed. | Unit with current and requested status equal. | Mentor/team same-status decision; Member 2 if history records no-ops. | BLOCKED — approval. |
| Unauthorized actor | Workflow action rejected before mutation; route-level unauthorized access remains rejected by Spring Security. | Policy unit with synthetic authenticated principal/authority; MockMvc for route boundary. | Role for each transition and public error behavior. | BLOCKED — approval for policy; current route authorization is independently covered. |
| Missing authentication context | HTTP request is rejected by the current security chain before controller/service invocation. Direct `WorkflowActor.from(null/unauthenticated)` must reject if tested as a unit guard. | MockMvc anonymous principal plus factory unit case; no DB. | No new business approval for existing route behavior; actor-boundary integration contract needed when wiring. | PARTIALLY READY; do not expect an HTTP 500 or bypass security. |
| Reopening restrictions | Only the explicitly approved source states/roles/evidence may reopen; otherwise no mutation or history write. | Unit policy cases and MockMvc role cases after rules are signed off. | Mentor/team reopening matrix, supervisor authority, required reason/evidence and Member 2 audit/history. | BLOCKED — approval and Member 2. |

### B. Transaction integration test specifications

| Scenario | Expected result | Mock/database setup | Required contract/approval | Readiness |
|---|---|---|---|---|
| Missing transaction | Return the explicit not-found/failure outcome from Member 1's lookup contract; do not create a dispute. | Unit: mock confirmed lookup adapter; contract test for adapter with controlled fixture. | Member 1 lookup signature and error semantics; approved API mapping. | BLOCKED — Member 1. |
| Transaction ownership mismatch | Reject without creating a dispute or revealing another customer's data. | Unit: lookup returns owner identity different from authenticated customer; persistence not touched. | Member 1 ownership mapping plus mentor/team handling/privacy decision. | BLOCKED — Member 1 and approval. |
| Eligibility boundary cases | Boundary dates produce results exactly matching approved inclusivity, timezone, clock, and exception rules. | Unit with injected fixed clock and verified posting date; mock lookup. | Member 1 authoritative posting-date source; mentor/team eligibility policy. | BLOCKED — Member 1 and approval. |
| Duplicate open dispute | Response and persistence match approved duplicate key/open-status/resubmission semantics; avoid cross-customer disclosure. | Unit for orchestration; PostgreSQL integration for constraint/locking where approved. | Mentor/team duplicate definition and Member 1 canonical ID; Member 2 race-safe design. | BLOCKED — approval and Members 1/2. |
| Repeated submission | Exact behavior (idempotent response, conflict, or other) must match approved contract; reference-number conflict remains covered separately. | Unit/API repeated request with same and distinct reference according to approved cases; DB if concurrency matters. | Mentor/team retry semantics; Member 1 reference-generation owner; API approval. | BLOCKED — approval and Member 1. |

### C. History and audit test specifications

| Scenario | Expected result | Mock/database setup | Required contract/approval | Readiness |
|---|---|---|---|---|
| Correct previous and new status | One history event records the actual persisted prior and requested new status, matching approved fields. | Unit verifies writer arguments; PostgreSQL read-back verifies persisted row. | Member 2 writer/schema; mentor/team event and transition requirements. | BLOCKED — Member 2 and approval. |
| Authenticated actor mapping | Stored actor resolves from server-authenticated identity, not request payload; missing mapping follows an explicit failure policy. | Unit for actor forwarding; DB integration with synthetic user/account. | Member 2 email-to-ID mapping and missing-user behavior. | BLOCKED — Member 2. |
| Timestamp recording | Timestamp source, timezone/precision, and event ordering match the approved contract. | Fixed clock for unit; real PostgreSQL read-back for persistence mapping. | Member 2 timestamp field/ownership; mentor/team audit semantics. | BLOCKED — Member 2 and approval. |
| Status/history atomicity | Both state and required event commit together, or neither does. | Disposable PostgreSQL and actual approved repositories/writer under one transaction manager. | Member 2 transaction manager and atomicity contract; approved history requirement. | BLOCKED — Member 2. |
| Rollback on history persistence failure | Failed required history write causes the status update to roll back and request to fail explicitly. | Force a real DB writer failure; read both status/history after transaction. A Mockito exception alone is not sufficient. | Member 2 writer/schema/transaction contract and approved failure behavior. | BLOCKED — Member 2. |
| Audit event completeness | Every approved action produces exactly the required event fields without unauthorized data exposure. | Real persistence integration test plus role/access tests. | Mentor/team audit scope and retention; Member 2 writer and schema. | BLOCKED — Member 2 and approval. |

### D. Security and API test specifications

| Scenario | Expected result | Mock/database setup | Required contract/approval | Readiness |
|---|---|---|---|---|
| Customer versus analyst permissions | Customer cannot update status; analyst can call only the routes currently permitted. Any per-transition distinction follows future approval. | MockMvc with existing `SecurityConfig`, synthetic principals, valid CSRF for authorization-specific assertions. | Existing route rules are current; finer transition policy needs mentor/team approval. | PARTIALLY READY; preserve existing tests. |
| Supervisor-only operation | Only approved supervisor identity/authority can perform the operation; ADMIN equivalence is not assumed. | MockMvc security integration with distinct roles once authority model exists. | Mentor/team role definition; Member 4 supervisor flow. | BLOCKED — approval and Member 4. |
| CSRF protection | State-changing requests without CSRF are rejected; valid-token requests proceed to authorization/controller behavior. | MockMvc with actual Spring Security filter chain. | Existing security contract; any new write route must retain CSRF. | READY as regression test preparation; no new route now. |
| Customer data isolation | Customer can read only owned dispute/status/history; another customer's resource is not disclosed (existing scoped lookup returns not found). | Unit/service tests for scoped query; later DB integration for mappings; MockMvc for route integration. | Existing ownership behavior for dispute reads; Member 2 history relation and Member 3 status/history visibility. | PARTIALLY READY for existing routes; history remains blocked. |
| Error response consistency | Existing validation/not-found/reference-conflict `ProblemDetail` shapes remain unchanged; new workflow errors use only approved status/details. | MockMvc with current advice; future exception cases after mapping approval. | Existing error contract; approval needed for new error mappings. | PARTIALLY READY for regression; new workflow mappings blocked. |
| Customer-visible status compatibility | Existing create/list/detail/reference status fields remain compatible and scoped. New status labels/history/SLA fields are omitted until agreed. | Existing controller contract tests and Member 3 portal integration tests after API changes. | Member 3 contract; mentor-approved status meanings; Member 2 history if timeline exposed. | PARTIALLY READY. |

### Integration checklists

#### Member 1 — transaction and reference contract

- [ ] Identify the owner/module and provide source for transaction entity,
  repository, service, or external API.
- [ ] Provide lookup method/route, request/response types, canonical identifier,
  timeout/availability, not-found and failure behavior.
- [ ] Identify authoritative transaction owner and its mapping to the
  authenticated customer.
- [ ] Identify official posting-date field, semantics, timezone and precision;
  clarify whether it differs from occurrence/settlement/ingestion timestamps.
- [ ] Define how the eligibility boundary consumes verified transaction facts
  and distinguishes missing, unavailable, mismatch and ineligible outcomes.
- [ ] Confirm reference-number generation owner, idempotency/retry behavior,
  and whether the existing required request field remains unchanged.
- [ ] Name reusable method signatures/adapter boundary; do not duplicate
  entities or APIs.

#### Member 2 — database, history and audit contract

- [ ] Verify actual deployed dispute/transaction/customer relationships and
  columns using authorized read-only evidence.
- [ ] Reconcile the current migration statements with accessible Flyway
  version/success history; relation existence alone is insufficient.
- [ ] Identify the existing status-history and audit writer/entity/repository
  owner, or explicitly state none exists.
- [ ] Confirm exact event fields, reason storage, actor/time source, retention,
  read/delete rules and failure behavior.
- [ ] Confirm authenticated email-to-user-ID mapping and missing/disabled
  account handling.
- [ ] Confirm shared transaction manager and demonstrated rollback behavior
  for dispute plus required history/audit writes.
- [ ] After duplicate semantics are approved, provide race-safe persistence
  protection and any separately approved schema-change path.

#### Member 3 — customer status and tracking

- [ ] Confirm existing customer create/list/detail/reference response fields
  consumed by the portal.
- [ ] Confirm which approved status labels and history entries are visible to
  customers and which are internal.
- [ ] Review any proposed history/status route, response DTO and ownership
  behavior before implementation.
- [ ] Confirm empty/loading/error and legacy-record behavior without assuming
  unverified history rows.

#### Member 4 — analyst and supervisor actions

- [ ] Identify analyst actions supported by the dashboard and existing route
  usage.
- [ ] Confirm supervisor role representation and whether it is distinct from
  ADMIN; do not infer equivalence.
- [ ] Confirm action reason/evidence capture and reopening approval flow after
  mentor decisions.
- [ ] Review transition-specific authorization while retaining existing
  route-level authorization and CSRF.

#### Member 6 — test and SLA coordination

- [ ] Preserve the Stage 11 baseline of 67 passing executions and canonical
  `.\mvnw.cmd test` command.
- [ ] Agree test ownership, synthetic fixtures, reports and merge/regression
  checkpoints.
- [ ] Obtain SLA start, deadline/calendar, warning, escalation and notification
  decisions from the mentor/team before writing expected SLA assertions.
- [ ] Plan isolated PostgreSQL integration testing only after Member 2 confirms
  schema/writer/transaction contracts; never use Neon/shared data.

## Stage 18 – Final Implementation Readiness Audit

### Task classification

| Task | Status | Reason |
|---|---|---|
| Maintain and refine the workflow blueprint, contract questions and API compatibility checklist | READY | Documentation-only work does not require missing runtime contracts. |
| Prepare synthetic unit/MockMvc test cases for existing security and scoped-read behavior | READY | Current behavior and test infrastructure exist; do not duplicate existing assertions. |
| Review existing workflow scaffold without registration or behavior changes | READY | Read-only technical work is independent of policy. |
| Add a no-op/success adapter or register `DisputeWorkflowService` | BLOCKED / not permitted as a readiness shortcut | Would activate or falsely satisfy unresolved integrations. |
| Implement Member 1 transaction lookup, ownership, posting date or eligibility adapter | BLOCKED | No Member 1 contract or authoritative facts. |
| Implement duplicate-open behavior | BLOCKED | Duplicate key/open states/resubmission require approval, and race-safe persistence needs Member 2. |
| Implement transition policy and transition-specific role restrictions | BLOCKED | No approved lifecycle, transition matrix, same-status rule or role mapping. |
| Implement supervisor reopening | BLOCKED | Supervisor identity, authority, prior states, reasons/evidence and audit behavior are not approved. |
| Implement history/audit persistence and actor mapping | BLOCKED | Member 2 writer, schema, migration state, fields and transaction behavior are not confirmed. |
| Add reason/history/customer tracking fields or routes | BLOCKED | API and portal contracts and storage requirements are unapproved. |
| Implement provisional credit, SLA/escalation, merchant/chargeback or write-off behavior | BLOCKED | Scope, criteria, values, owners and persistence/integrations are unresolved. |
| Verify workflow against real database | BLOCKED | No authorized test schema contract or confirmed history/transaction persistence; Stage 11 tests are not database integration tests. |

### Dependency-respecting implementation order

1. **First required teammate response:** Member 1 transaction contract
   (lookup owner/signature, canonical ID, ownership, posting date, outcomes,
   reference generation). This is the first external technical dependency for
   transaction-dependent work, not permission to code before policy approval.
2. **First required database verification:** Member 2/database owner provides
   authorized schema and migration-history evidence, then confirms persistence
   owners and transaction behavior. Do not use catalog names as full schema
   verification or run migrations during verification.
3. **First required mentor approval:** a versioned/recorded decision for
   statuses/meanings, initial status, complete transition and role matrix,
   same-status handling, reopening/supervisor rules, duplicate semantics, and
   transaction eligibility. Additional optional modules need their own
   decisions.
4. Finalize API compatibility with Members 3/4 and the current consumer
   contracts; only then implement any controller adaptation.
5. Wire one real integration at a time: transaction adapter; approved
   duplicate policy/persistence; authenticated actor and transition policy;
   Member 2 history/audit writer atomically; approved exception mappings.
6. Add tests alongside each approved change, run focused suites and the
   canonical backend test command, then run isolated PostgreSQL tests for
   persistence/concurrency and portal/security compatibility checks.
7. Add any separately approved provisional-credit, SLA, merchant/chargeback,
   or write-off capabilities only with their owners and independent
   acceptance criteria.

### First safe production-code change

**None is established.** With Member 1/2 contracts and mentor policy approval
still unavailable, even wiring an existing scaffold into a controller or
service risks activating unapproved behavior. Continue with documentation and
test preparation; do not edit production code until a specific rule-free
change is identified and confirmed to preserve API/security behavior.

### Required regression tests and completion acceptance

- Keep all existing Stage 11 cases for customer create/list/detail/reference,
  analyst list/status, role enforcement, session authentication, CSRF,
  duplicate reference, sanitized errors and actor invariants.
- Add only non-duplicative tests for changed integration boundaries:
  controller-to-service actor forwarding, policy outcomes from the approved
  matrix, transaction outcomes from Member 1's contract, and exception
  mappings from the approved API contract.
- Use a real isolated PostgreSQL integration test to prove status/history
  commit and rollback, actor mapping, and concurrent duplicate protection
  where required. Mocks alone cannot satisfy those criteria.
- Preserve customer ownership isolation for ID/reference/history reads and
  keep route-level role authorization plus CSRF.
- Acceptance for the module requires: all in-scope decisions cited to
  approved contracts; no duplicate entities/repositories/tables; no
  success-shaped fallback for unavailable dependencies; approved transitions
  enforced; saved actor identity trusted; status/history atomicity proven;
  duplicate rule race-safety proven if required; existing customer/analyst
  API contracts compatible; canonical `.\mvnw.cmd test` exits 0 with no
  regression from the recorded 67-pass baseline; and every explicitly
  deferred feature listed as out of scope.

### Stage 16–18 conclusion

**Functional implementation is not ready.** Documentation and test
specification work can proceed; no first safe production-code change has been
identified. Member 1 transaction details, Member 2 schema/history/audit
contracts and migration verification, and mentor/team business approvals
remain prerequisites. Runtime behavior remains unchanged by these stages.

## Stage 33 — Current-Code Implementation Plan (Dependency-Gated)

### Plan status

This is an implementation sequence grounded in the current repository, not
authorization to execute blocked steps. Stage 32 found no confirmed
transaction/history contract or mentor-approved transition/duplicate rules.
The plan therefore identifies exact integration seams and gates; it does not
choose business-rule values, add API behavior, or activate incomplete
scaffolding.

### Repository surfaces and intended ownership

| Surface | Current responsibility | Planned use after its gate is satisfied |
|---|---|---|
| `src/main/java/com/virtusa/dispute/controller/DisputeController.java` | Existing create/read/status/delete/reference routes. Create sends authenticated email to service; PUT/PATCH status do not forward authentication. | Preserve every route, DTO, status code, response shape, route role and CSRF requirement. Derive `WorkflowActor` from the Spring `Authentication` only when approved workflow orchestration is ready. |
| `src/main/java/com/virtusa/dispute/service/DisputeService.java` | Existing create and status writes plus current read/delete behavior; create resolves the authenticated customer profile and checks reference uniqueness. | Avoid two competing write paths. If approved orchestration replaces the write methods, delegate the existing controller write paths to one workflow owner and retain/reuse existing reads/deletes. Preserve profile-derived customer identity and reference-conflict behavior. |
| `src/main/java/com/virtusa/dispute/workflow/DisputeWorkflowService.java` | Inactive scaffold with repository-backed create/status orchestration and interface collaborators. | Become the single write orchestrator only after real policy, transaction, history/audit collaborators and API exception contracts are supplied. Do not register now. |
| `src/main/java/com/virtusa/dispute/workflow/DisputeTransitionPolicy.java` | Functional interface only. | Implement from the exact approved status graph, same-status result, actor/role permissions, and reopening rules; do not infer from enum order or current route roles. |
| `src/main/java/com/virtusa/dispute/workflow/TransactionEligibility.java` | Functional interface only. | Adapt to Member 1's actual lookup and typed outcomes, then apply only mentor-approved criteria. Do not create a transaction entity/service in Member 5's module. |
| `src/main/java/com/virtusa/dispute/workflow/DisputeStatusHistory.java` | History write interface only. | Delegate to Member 2's confirmed writer/entity/repository and shared transaction manager. Do not create duplicate history/audit mappings. |
| `src/main/java/com/virtusa/dispute/workflow/WorkflowActor.java` | Captures authenticated principal email and authorities. | Reuse as the server-derived actor input. Resolve a persisted user ID only through the confirmed Member 2 identity contract; never accept it from JSON. |
| `src/main/java/com/virtusa/dispute/repository/DisputeRepository.java` | Existing ID/customer/reference lookups and unique reference check. | Add a duplicate-open query only after transaction identity, customer scope, open-status set, resubmission semantics, and database concurrency strategy are approved. |
| `src/main/java/com/virtusa/dispute/auth/repository/AppUserRepository.java` | `findByEmailIgnoreCase` and account existence lookups. | Candidate for actor-ID lookup if Member 2 confirms this as the canonical mapping and specifies missing/disabled-account behavior. |
| `src/main/java/com/virtusa/dispute/exception/GlobalExceptionHandler.java` | Current auth, dispute, validation and request errors. | Add mappings only for approved workflow exception-to-HTTP contracts; avoid exposing transaction/customer data. |
| `src/test/java/com/virtusa/dispute/service/DisputeServiceTest.java`, `src/test/java/com/virtusa/dispute/controller/DisputeControllerTest.java`, `src/test/java/com/virtusa/dispute/security/DisputeSecurityTest.java`, `src/test/java/com/virtusa/dispute/workflow/WorkflowActorTest.java` | Existing service/controller/filter-chain tests. | Preserve and extend these at changed seams; move or update write-path unit assertions if write ownership is delegated. |

No separate Spring Boot project, replacement entity, schema, migration, JWT
flow, or frontend rewrite is part of this plan.

### Ordered implementation slices and entry criteria

| Plan item | Scope and exact surfaces | Entry gate | Required verification |
|---|---|---|---|
| P0 — Contract baseline | Update the integration contract and tracker with source-linked Member 1 transaction fields/lookup/errors; database owner and Member 2 persistence writer/schema/history; mentor/team decision record; Member 3/2 consumer compatibility and Member 4/6 scope. | **Not met.** Written, attributable contracts/approvals must be available. | Trace every behavior and error expected by later tests to an explicit approved source. |
| P1 — Transition policy | Implement the policy behind `DisputeTransitionPolicy`; preserve the current `DisputeStatus` enum unless an approved decision explicitly changes it. Cover only the approved graph and role/action matrix. | Mentor-approved statuses, meanings, transition table, same-status handling, role rules and reopening/reason rules. | Focused policy unit tests for every allowed/denied edge and actor class; no repository mutation on rejection. |
| P2 — Transaction lookup and eligibility | Implement an adapter behind `TransactionEligibility` that calls/reuses Member 1's actual transaction lookup, verifies ownership using its trusted identity, and evaluates the approved date/policy contract. | Member 1 service/API, canonical key, owner mapping, official posting date, outcomes/errors; mentor approval for eligibility/120-day semantics. | Adapter contract tests for found/missing/unavailable/ownership mismatch and eligibility boundaries exactly as approved. No fabricated fallback. |
| P3 — Duplicate-open detection | Extend existing `DisputeRepository` and the single create workflow only for the approved duplicate key and status set; keep unique `referenceNo` protection. Add database-level enforcement only if the database owner approves its design. | Mentor/team duplicate definition and resubmission behavior; canonical transaction key from Member 1; database owner concurrency/constraint decision. | Unit tests plus isolated PostgreSQL concurrent-submission/read-back test if race safety is required. No migration authored by Member 5. |
| P4 — History/audit and actor persistence | Implement the existing `DisputeStatusHistory` seam by reusing the named Member 2 writer; resolve actor ID from trusted server identity through the confirmed user mapping. Coordinate audit separately if audit events are required. | Authorized actual schema and readable Flyway-history evidence; Member 2 writer/fields/identity/transaction contract; approved event scope/retention. | Isolated PostgreSQL tests prove actor mapping and status/history commit/rollback. Audit tests only for approved events. |
| P5 — Single workflow write path | Wire the fully backed workflow service once its collaborators exist. Update `DisputeController` create/PUT/PATCH to delegate without changing routes or payloads. Refactor `DisputeService` to avoid duplicate competing write implementations while retaining shared read/delete operations. | P1–P4 dependencies for whichever action is being activated, and API compatibility sign-off from the customer/analyst owners. | Service orchestration tests; controller response-parity tests; existing role/session/CSRF tests remain green; transaction integration assertions run against the approved test database. |
| P6 — Error mapping and consumer regression | Map approved typed workflow errors in `GlobalExceptionHandler`; coordinate expected status/detail with Members 2/3 and any relevant API consumers. | Approved public error responses for transition, duplicate-open, transaction missing/inaccessible/ineligible, and history failure. | Assert ProblemDetail shape/status and no sensitive cross-customer data; frontend current create/status flows remain compatible. |
| P7 — Optional capabilities | Provisional credit/reversal, SLA/escalation, merchant/chargeback, write-off, DisputeIQ and EvidenceGuard are separate features, not implied by core workflow. | Separate scope, owner, policy, API/data contracts and acceptance criteria for each capability. | Feature-specific tests and approvals; omit from core workflow until then. |

### Testing and regression plan

- **Current primary backend tier:** existing Maven/JUnit 5/Mockito/MockMvc
  under the canonical `.\mvnw.cmd test`; latest recorded baseline is 73
  passing tests. Add focused unit tests for policy and orchestration, then
  filter-chain MockMvc tests for actor propagation, route-role preservation,
  CSRF, existing request/response compatibility, and approved error mappings.
- **Persistence tier:** use a disposable PostgreSQL test database for actual
  status/history atomicity, actor foreign-key mapping, and any required
  duplicate concurrency guarantee. The current `pom.xml` has no Testcontainers
  dependency; choose and add test infrastructure only after database-owner
  approval and a working isolated test-schema contract. Never test writes
  against Neon/shared data.
- **External transaction boundary:** unit-test the eligibility adapter against
  Member 1's confirmed interface using deterministic contract fixtures; add
  protocol-level contract tests only if the confirmed integration is remote.
- **Browser tier:** backend API changes alone use the backend test stack; if
  approved response changes affect customer/analyst SPA flows, coordinate a
  browser regression with the frontend owners separately. The existing
  frontend contains no test suite reported in the reviewed member status.
- **Per-slice acceptance:** run relevant focused tests, then the canonical
  Maven suite; report exact pass/fail/error/skip counts. A mocked collaborator
  does not count as evidence for database commit/rollback, deployed schema, or
  concurrency.

### Requirements crosswalk to the requested priorities

| User priority | Plan items | Current status |
|---|---|---|
| Workflow orchestration and transition validation | P1, P5, P6 | Blocked on approved rules and integration contracts. |
| Transaction eligibility | P2 | Blocked on Member 1 facts and mentor policy. |
| Duplicate-open prevention | P3 | Blocked on duplicate semantics and database strategy. |
| Status history/audit | P4, P5 | Blocked on persistence owner/schema/writer and audit scope. |
| Authenticated actor handling | P4, P5 | Existing actor/email primitives are reusable; persisted actor mapping and controller wiring are unconfirmed. |
| API compatibility and tests | P5, P6 and Testing plan | Preserve existing routes/auth/CSRF/portal behavior; additions wait for approval. |

**Stage 33 outcome:** A concrete, dependency-gated code map and test sequence
is documented. It is not an executable authorization to implement policy
features because Stage 32 did not verify the required contracts/approvals.
Stage 34 therefore has no safe production-code change to begin at this time.
