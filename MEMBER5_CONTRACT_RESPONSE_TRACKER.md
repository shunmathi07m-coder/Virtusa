# Member 5 Contract Response Tracker

## Evidence status

This tracker distinguishes evidence in the current Java application and local
draft documentation from confirmation by Member 1, Member 2, or the
team/mentor. A codebase finding or a proposed migration field is not a teammate
confirmation and does not establish that a database object is deployed.

No Member 1/2 response or formal workflow approval is recorded in the reviewed
project materials. All unanswered items remain pending. The existing create
and status endpoints and runtime behavior are unchanged; workflow scaffolding
is not activated.

## Integration and approval tracker

| Requirement | Responsible member | Current evidence | Confirmation received? | Missing information | Implementation impact |
|---|---|---|---|---|---|
| Transaction entity and repository | Member 1/2 | No transaction entity or repository was found in backend Java. The V2 migration draft proposes a `transactions` table; this is draft-only and does not prove a deployed table or Java mapping. | No | Confirm whether an entity/repository exists in another module, its owner, and whether it is approved/deployed. | Blocks direct persistence lookup and mapping assumptions. |
| Transaction lookup method or API | Member 1/2 | No transaction service, lookup method, or transaction endpoint was found in backend Java. `TransactionEligibility` is an isolated interface scaffold, not a lookup implementation. | No | Identify the existing API/service, method or route, request/response contract, canonical identifier, and error behavior. | Blocks Member 5 from reusing a real transaction lookup. |
| Transaction fields needed by Member 5 | Member 1/2 | Current dispute request accepts `transactionId` and `amount`. Draft V2 proposes transaction reference, customer ID, amount, currency, `occurred_at`, merchant name, and creation time; none are confirmed as returned or deployed transaction facts. | No | Confirm actual field names/types available from the authoritative transaction source and which may be used for workflow checks. | Blocks eligibility integration without invented fields or assumptions. |
| Transaction-to-customer ownership mapping | Member 1/2 | Current dispute creation looks up `Customer` from authenticated account email and associates that customer to the dispute. No transaction-owner check is implemented. | No | Confirm the authoritative transaction owner identifier, how it maps to the authenticated customer, and behavior for missing/mismatched ownership. | Blocks safe transaction ownership validation. |
| Official transaction posting date | Member 1/2 | No transaction date is mapped in Java. Draft V2 has `occurred_at`; there is no evidence or decision that this is the official posting date. | No | Name the authoritative date field/source and clarify its meaning relative to occurrence, settlement, and ingestion/creation timestamps. | Blocks any date-based check; `occurred_at` must not be presumed to be posting date. |
| Eligibility validation and reusable service methods | Member 1/2; team/mentor for criteria | The isolated `TransactionEligibility.validate(DisputeRequest, WorkflowActor)` interface exists. No implementation or approved eligibility criteria were found. | No | Confirm reusable transaction service methods, validation ownership, approved criteria, and typed outcomes for unavailable, missing, or ineligible transactions. | Blocks production eligibility checks; no fake or success-shaped fallback is acceptable. |
| Duplicate transaction identity | Team/mentor, with Member 1/2 identifier input | Current service checks duplicate dispute reference numbers only. No duplicate-open rule or transaction identity query exists. | No | Decide whether identity uses request `transactionId`, a canonical transaction record ID, customer plus transaction, or another approved key. | Blocks duplicate-open matching and repository query design. |
| Statuses that count as open | Team/mentor | Current enum contains `OPEN`, `UNDER_REVIEW`, `RESOLVED`, and `REJECTED`; code does not classify which statuses count as open for duplicate detection. | No | Formally approve the applicable status set and definition of closed. | Blocks duplicate-open detection. |
| Resubmission after a previous case is closed | Team/mentor | No resubmission rule was found in code or confirmed project decisions. | No | Decide whether a new dispute can be filed for the same transaction after closure and define closure for this purpose. | Blocks duplicate decision behavior. |
| Duplicate submission handling | Team/mentor; Member 1/2 for API compatibility | Existing reference-number conflicts use `DuplicateReferenceException` and HTTP conflict handling. No open-dispute duplicate response is specified. | No | Decide response status/body and whether/how an existing dispute may be referenced without exposing another customer's data. | Blocks API behavior for duplicate-open cases. |
| Database-level duplicate protection | Member 2 and team/mentor | Existing reference number is unique in the current entity mapping. No database protection for duplicate-open disputes is implemented. | No | Approve the duplicate key/status rule, whether concurrent requests require a database constraint or other serialization, and any schema change through Member 2's process. | Blocks claims of race-safe duplicate-open protection; no schema change is proposed here. |
| Transaction and dispute database relationships | Member 2 | Current `Dispute` maps to the existing `Customer`, but not to a transaction. Draft V2 proposes nullable `disputes.transaction_record_id` and a transaction customer relationship. The database review says draft migrations are not executed and these structures are not mapped. | No | Confirm approved/deployed relationships, canonical keys, and any existing persistence owner. | Blocks repository integration; no relationship or entity should be inferred from draft SQL. |
| Status-history persistence | Member 2 | No Java history entity/repository/API was found. Draft V2 proposes `status_history`, but project database documentation identifies it as unmapped draft functionality and says migrations have not been executed. | No | Confirm the existing approved/deployed storage, owning service/entity/repository, and write contract to reuse. | Blocks recording history without duplicating persistence or assuming a table exists. |
| Audit logging scope and persistence | Member 2; team/mentor for audit requirements | No mapped audit entity/repository or workflow audit writer was found. Draft V2 proposes `audit_events`; this is not confirmed deployed or approved behavior. | No | Decide whether status changes use status history, audit events, both, or another existing mechanism; confirm scope, fields, access, and retention. | Blocks audit integration and prevents claiming audit records are written. |
| Actor ID mapping | Member 2 | Existing authentication stores email as the session principal and authorities server-side. Draft status history refers to nullable `changed_by_user_id`; no approved email-to-user-ID workflow mapping was found. | No | Confirm the authoritative identity lookup and treatment of missing/deleted accounts or system actors. | Blocks reliable actor attribution in persisted history. |
| History fields and reason storage | Member 2; team/mentor for reason requirements | Draft V2 proposes dispute ID, from-status, to-status, changed-by user ID, and timestamp. It does not define a reason field. The draft is not proof of deployed schema. | No | Confirm required fields, timestamp ownership/time source, whether a reason/comment is required, and the approved storage location for it. | Blocks final history contract and any reason-bearing action API design. |
| Atomic status and history updates | Member 2 | Current status updates persist the dispute only. No history adapter exists to verify shared transaction behavior. | No | Confirm whether history persistence participates in the same transaction and whether failures roll back the status change. | Blocks safe activation of status-history integration. |
| History read access, retention, and delete behavior | Member 2; team/mentor | No history API or retention policy was found in current code. Team integration documentation lists history, audit retention, and delete behavior as unresolved. | No | Confirm who can read history, retention duration, deletion/archival behavior, and whether case deletion is allowed when history exists. | Blocks complete lifecycle and authorization design. |
| Complete status set | Team/mentor | Current enum defines four statuses: `OPEN`, `UNDER_REVIEW`, `RESOLVED`, and `REJECTED`. This is current implementation, not approval of any future status or lifecycle. | No formal approval | Confirm the approved status vocabulary and explicitly approve or reject any proposed additions. | Blocks final policy implementation; no new statuses will be introduced by Member 5. |
| Allowed status transitions | Team/mentor | Current service directly assigns the requested enum; no transition policy is implemented or approved. A previously discussed matrix was explicitly provisional. | No | Formally approve the complete from/to transition matrix, including terminal and reopening behavior. | Blocks transition enforcement. |
| Role permissions for each transition | Team/mentor; Member 1 for existing security coordination | Existing security configuration permits analysts/admins on status PUT/PATCH and customers on create. It does not define a transition-specific role matrix. | No | Confirm per-transition roles, assignment/ownership constraints, and any supervisor-specific authority. | Blocks transition-level authorization; preserve existing route gates until approved. |
| Same-status update behavior | Team/mentor | Existing direct assignment permits a request whose status equals the current status; no explicit same-status policy was found. | No | Decide reject, accept, or no-op semantics and whether history is written. | Blocks consistent transition and history behavior. |
| Terminal statuses and closure definition | Team/mentor | Enum has `RESOLVED` and `REJECTED`, but their terminality or equivalence to “closed” is not encoded. | No | Identify terminal states and define closure for workflow, reporting, and duplicate detection. | Blocks transition and duplicate-open status classification. |
| Reopening and supervisor approval | Team/mentor | No reopening operation or supervisor-approval path was found in current APIs or services. | No | Decide if reopening is allowed and specify approving role, reason/evidence, actor attribution, and history requirements. | Blocks any reopen behavior; do not infer a supervisor role or approval flow. |
| Rejection and closure reasons | Team/mentor; Member 2 for storage | Current status request accepts only a status; no reason for transition is represented. Draft `status_history` contains no reason field. | No | Decide whether reasons are required, controlled/free text, and where they are stored. | Blocks reason validation or storage without API/schema approval. |

## Implementation readiness

### Confirmed and ready

- Preserve the existing create and status endpoint behavior and API shapes.
- Keep server-side session authentication, existing route authorization, and
  CSRF protections unchanged.
- The authenticated session currently provides an email principal and
  server-side authorities.
- Isolated workflow scaffolding exists, but it is not activated.
- Current code checks duplicate reference numbers; it does not check duplicate
  open disputes.

### Awaiting Member 1

- Transaction lookup owner/API/service and reusable method.
- Canonical transaction identifier and real lookup response/error contract.
- Transaction fields available for validation.
- Transaction-to-customer ownership mapping and mismatch behavior.
- Official transaction posting-date source.

### Awaiting Member 2

- Approved/deployed transaction and dispute persistence relationships.
- Existing history/audit storage owner and Java persistence contract.
- Actor email to persisted user-ID mapping.
- Required history attributes, reason storage, access, retention, and delete
  behavior.
- Transactional atomicity/rollback behavior for status plus history.
- Any database-level duplicate protection design after the rule is approved.

### Awaiting mentor/team approval

- Eligibility criteria and outcomes.
- Duplicate identity, open-status set, resubmission behavior, and response.
- Complete status set and transition matrix.
- Role permissions per transition, same-status behavior, terminal states,
  reopening and supervisor-approval requirements.
- Rejection/closure reason requirements and storage expectations.

No pending item above is represented as confirmed by a teammate. Runtime
workflow integration is not ready until the relevant Member 1/2 contracts and
formal team/mentor decisions are available.

## Draft message for Member 1

> Hi, I’m preparing Member 5’s dispute-workflow integration. Could you confirm
> whether a transaction entity/repository or lookup API/service already exists,
> and share its owner, lookup method/route, canonical transaction identifier,
> response fields, and error behavior? Please also clarify how the transaction
> is tied to the authenticated customer and which field is the official posting
> date. The V2 `occurred_at` field is only a draft; I’m not assuming it is the
> posting date. If there are reusable service methods, please point me to them.
> No eligibility rules are assumed yet.

## Draft message for Member 2

> Hi, I’m preparing Member 5’s workflow integration. Could you confirm the
> approved/deployed transaction and dispute relationships, and whether an
> existing status-history or audit persistence implementation should be reused?
> If history is available, please share its entity/repository/service contract,
> required fields and reason handling, retention/read rules, and how the session
> email maps to the actor user ID. Could you also confirm whether status and
> history can commit/rollback atomically, and whether database-level duplicate
> protection is planned after the duplicate rule is approved? I’m treating V2 as
> draft-only and will not add entities, tables, or migrations.

## Stage 9B — Integration response collection

This section provides checklists and templates for recording actual responses.
It does not record any teammate response or approve any workflow rule. All
questions below remain **Pending** until supported by an explicit response and
evidence or a formal team/mentor decision. The V2 migration remains draft-only;
its proposed schema is not evidence of deployed database functionality.

### Member 1 response checklist

Record each item as **Pending** until Member 1 responds:

- [ ] Confirm whether a transaction entity, repository, service, or API exists,
  who owns it, and whether it is approved and available to this backend.
- [ ] Provide the lookup method or route, request and response contract,
  canonical transaction identifier, and error behavior.
- [ ] Identify the actual verified transaction fields available to Member 5,
  including field names and types.
- [ ] Confirm the authoritative transaction-owner identifier and how it maps
  to the authenticated customer; specify missing-owner and ownership-mismatch
  behavior.
- [ ] Identify the official transaction posting-date source and field. Explain
  how it differs from occurrence, settlement, or ingestion/creation timestamps.
  Do not assume draft `occurred_at` is the posting date.
- [ ] Identify reusable service methods and the appropriate owner/location for
  eligibility validation once criteria are approved.
- [ ] Explain how unavailable, missing, and ineligible transactions should be
  represented as distinct outcomes, if applicable.

Eligibility criteria and outcomes remain subject to mentor/team approval;
Member 1's technical response alone does not approve banking rules.

### Member 2 response checklist

Record each item as **Pending** until Member 2 responds:

- [ ] Confirm approved transaction/dispute relationships, canonical keys, and
  persistence owners. State whether the target database schema was verified.
- [ ] Identify the existing approved status-history or audit mechanism, whether
  it is available in the target database, and its Java entity/repository/service
  write/read contract.
- [ ] Confirm how the authenticated session email maps to a persisted actor ID,
  if required, and how an unresolved/deleted account or system actor is handled.
- [ ] Confirm required history attributes, timestamp source, whether a
  reason/comment is required, and where that reason is stored.
- [ ] Confirm whether dispute creation is recorded in the history stream or
  whether history is limited to status changes.
- [ ] Explain how history writes share a transaction with status updates and
  what rollback behavior applies if either write fails.
- [ ] Confirm audit scope, history read access, retention, archival, and
  deletion behavior.
- [ ] After duplicate semantics are approved, advise whether database-level
  duplicate protection is needed and identify the approved persistence/change
  process. No schema change is approved by this tracker.

### Mentor/team approval checklist

Each decision remains **Pending** until formally approved:

- [ ] Eligibility criteria and expected outcomes.
- [ ] Duplicate transaction identity, whether customer identity is part of the
  key, statuses counted as open, resubmission after closure, and duplicate
  response behavior.
- [ ] Whether race-safe/database-level duplicate protection is required.
- [ ] Complete approved status set and exact allowed transition matrix.
- [ ] Roles permitted for each transition and any assignment, ownership, or
  supervisor constraints.
- [ ] Same-status update behavior and whether it creates history.
- [ ] Terminal statuses and the meaning of “closed.”
- [ ] Whether reopening is allowed and, if so, required approval, evidence or
  reason, actor attribution, and history behavior.
- [ ] Whether rejection and closure require reasons, permitted reason format,
  and storage/API expectations.
- [ ] Whether notes, evidence, or merchant responses require separate roles or
  approval policies.
- [ ] Public HTTP status and error-message decisions for new workflow failures,
  consistent with the existing ProblemDetail format and API compatibility.

### Member 1 response-recording template

```text
Respondent / role:
Response date:
Evidence or source (code, API contract, schema verification, or decision record):

1. Transaction entity/repository/service/API and owner:
2. Lookup method/route, request, response, identifier, and failure behavior:
3. Verified transaction fields available to Member 5 (names and types):
4. Authoritative transaction-owner field and customer mapping:
5. Missing or mismatched owner behavior:
6. Official posting-date field/source and semantics:
7. Reusable service methods and eligibility validation owner:
8. Outcomes for unavailable, missing, or ineligible transaction:
9. Limitations or unanswered items:

Status per item: Pending | Confirmed | Not available
Implementation impact / follow-up:
```

### Member 2 response-recording template

```text
Respondent / role:
Response date:
Evidence or source (code, API contract, schema verification, or decision record):

1. Approved/deployed transaction and dispute relationships and canonical keys:
2. Target database/schema verified? Evidence:
3. Existing persistence owner(s) to reuse:
4. Status-history mechanism, availability, and Java write/read contract:
5. Actor email-to-user-ID mapping and unresolved-actor behavior:
6. Required history fields, timestamp source, and reason/comment storage:
7. Should dispute creation be recorded in the history stream?
8. Atomic status/history transaction and rollback behavior:
9. Audit scope, read access, retention, archival, and delete behavior:
10. Duplicate protection after rule approval:
11. Limitations or unanswered items:

Status per item: Pending | Confirmed | Not available
Implementation impact / follow-up:
```

For either template, mark an item **Confirmed** only when a response is
supported by its cited evidence or an explicit formal decision. A draft
migration by itself does not confirm deployed schema.

### Updated implementation readiness summary

#### Confirmed and ready

- Preserve existing create and status endpoint behavior and API shapes.
- Preserve server-side session authentication, existing route authorization,
  and CSRF protections.
- The authenticated session provides an email principal and server-side
  authorities.
- The isolated workflow scaffolding remains inactive.
- Current code checks duplicate reference numbers, not duplicate open disputes.
- Stage 9A backend test baseline completed successfully:
  **63 passed, 0 failed, 0 errors, 0 skipped** (63 total; build success,
  exit code 0). Maven emitted two HTTP 401 dependency-feed metadata warnings;
  they did not prevent the test run.

#### Awaiting Member 1

- Transaction lookup owner/API/service and reusable method.
- Canonical transaction identifier, lookup response, and error contract.
- Verified transaction fields, transaction-to-customer ownership mapping, and
  mismatch behavior.
- Official transaction posting-date source and semantics.
- Technical eligibility integration method and outcomes; eligibility rules
  still require mentor/team approval.

#### Awaiting Member 2

- Approved/deployed transaction and dispute persistence relationships and
  verified target schema.
- Existing history/audit storage owner and Java persistence contract.
- Actor email-to-persisted-user-ID mapping.
- Required history attributes, timestamp and reason storage, access, retention,
  archival, and delete behavior.
- Atomic status/history transaction and rollback behavior.
- Database-level duplicate-protection recommendation after duplicate rules are
  approved.

#### Awaiting mentor/team approval

- Eligibility criteria and outcomes.
- Duplicate identity, open-status set, resubmission behavior, response, and
  race-safety requirements.
- Complete status set, transition matrix, and role permissions.
- Same-status behavior, terminal statuses, reopening, and supervisor approval.
- Rejection/closure reason requirements and storage/API expectations.

The Stage 9A result establishes a passing baseline for the existing tests only;
it does not verify workflow runtime integration or approve business rules.
Unanswered integration items remain **Pending**. Functional workflow
implementation is **not ready**, and scaffolding must remain inactive until
the applicable Member 1/2 contracts and formal mentor/team decisions are
recorded.

## Stage 9C — Teammate response review and contract verification

### Response review outcome

No completed response from Member 1 or Member 2 was found in the reviewed
project materials. No separate Member 1 or Member 2 response documents were
found under `backend/docs`. No formal mentor/team workflow approval was found.
This records the result of the review; it does not infer a response or approval
from silence. All unanswered workflow and integration requirements remain
**Pending**.

### Verified source and migration findings

These are findings from the reviewed backend code and project documentation,
not teammate confirmations or mentor/team approvals:

- No transaction entity or transaction service implementation was found in
  backend Java. The existing dispute stores its transaction identifier as a
  string; the workflow eligibility type is not a transaction lookup.
- No persisted status-history or audit implementation was found in backend
  Java. The history interface is scaffolding and does not write records.
- `TransactionEligibility` and `DisputeStatusHistory` are workflow interfaces
  only; no runtime adapters were verified. The workflow service remains
  unregistered and inactive.
- Existing status updates save the requested status without enforcing an
  approved transition matrix. No approved matrix was found in the reviewed
  materials.
- V2 and the other referenced V1–V4 migration files are not verified as
  deployed. The team integration document states that migrations remain
  unapplied and the Neon schema has not been verified. Draft SQL is not proof
  of deployed tables or persistence contracts.

### Stage 9C implementation readiness table

“Evidence verified” below means current source/documentation evidence only. It
does not mean that a teammate confirmed a contract or that the mentor/team
approved a business rule.

| Requirement | Response received | Evidence verified | Approval needed | Status | Next action |
|---|---|---|---|---|---|
| Transaction entity, lookup, fields, ownership, and posting date | No completed Member 1/2 response found. | No transaction entity/service implementation found in backend Java; request and draft-schema evidence are documented above. | Member 1 technical contract; mentor/team for eligibility criteria. | Pending | Obtain Member 1's completed response and supporting code/API evidence. |
| Eligibility integration and outcomes | No completed Member 1 response or mentor/team decision found. | Eligibility interface is scaffolding only; no implementation or criteria were verified. | Member 1 technical integration details and mentor/team approval of rules. | Pending | Confirm the real lookup and outcome contract, then obtain criteria approval. |
| Transaction/dispute persistence relationships | No completed Member 2 response found. | Current dispute has no mapped transaction relation; migrations and target schema are not verified as deployed. | Member 2 and the responsible schema owner. | Pending | Obtain a verified deployed-schema and persistence-owner response. |
| Status-history/audit persistence and actor mapping | No completed Member 2 response found. | No persisted Java history/audit implementation was found; workflow history interface is scaffolding only. | Member 2 persistence contract; mentor/team for audit scope and requirements. | Pending | Obtain the approved history/audit contract and actor identity mapping evidence. |
| Atomic status and history writes | No completed Member 2 response found. | Current status update has no history adapter, so atomicity cannot be verified from an integration. | Member 2. | Pending | Obtain the transaction/rollback contract; verify later with an integration test. |
| Duplicate-open detection and database protection | No teammate response or mentor/team decision found. | Existing code checks duplicate reference numbers only; no duplicate-open rule/query was verified. | Mentor/team for semantics; Member 1 for transaction identity; Member 2 for persistence design. | Pending | Approve identity, open-status, resubmission, response, and race-safety rules before designing persistence. |
| Status set, transitions, role rules, and reasons | No formal mentor/team approval found. | Current enum and route-level authorization exist; no approved transition matrix is recorded. | Mentor/team. | Pending | Obtain formal approval for the complete workflow policy. |
| Existing API, session authentication, authorization, and CSRF behavior | No new teammate contract required to verify existing behavior. | Existing routes/security are present; Stage 9A suite passed (63 passed, 0 failed, 0 errors, 0 skipped). | None to preserve current behavior. | Confirmed (existing behavior only) | Keep unchanged and retain regression tests; this does not confirm workflow integration. |
| Functional workflow implementation | No teammate responses or formal approvals found. | Required policy and integration implementations remain absent; scaffolding is inactive. | Member 1, Member 2, and mentor/team as applicable. | Pending | Do not activate scaffolding or implement workflow rules. |

No workflow row is marked **Ready for implementation**. “Confirmed” above is
limited to the existing API/security behavior and passing baseline, not to new
workflow requirements.

### Prioritized next steps

1. **Collect actual responses and evidence.** Ask Members 1 and 2 to complete
   their respective Stage 9B templates. Record cited code, API contracts, or
   schema verification; leave unanswered fields Pending.
2. **Verify technical contracts.** Check any referenced Java types, APIs, and
   persistence owners against the supplied evidence. Have the responsible
   owner verify deployed schema; do not infer deployment from migration files.
3. **Obtain formal workflow decisions.** Secure mentor/team approval for
   eligibility, duplicate detection, statuses, transitions, permissions,
   reasons, and error behavior before implementing those rules.
4. **Implement only confirmed integrations.** Reuse Member 1/2-owned
   components. Do not create duplicate entities, repositories, or tables.
   Preserve existing routes, response compatibility, session authentication,
   authorization, and CSRF.
5. **Add targeted validation.** Test delegation, actor forwarding, failure and
   rollback behavior, and existing API/security compatibility. Compare the
   complete backend test run with the recorded Stage 9A baseline.

Until the missing responses, evidence, and formal approvals are recorded,
functional workflow implementation is **not ready** and scaffolding must remain
inactive.

## Stage 12 — Integration response collection and verification

### Response evidence distinction

No completed response to the Member 1/Member 2 Stage 9B checklists was found.
The workspace does contain [MEMBER_1_HANDOVER.md](MEMBER_1_HANDOVER.md), a
historical Member 1 handover, and [NEON_FRESH_PREFLIGHT.md](NEON_FRESH_PREFLIGHT.md),
a sanitized read-only schema report. These are evidence artifacts, not
completed answers to the requested integration contracts. The handover
explicitly describes its state as historical; the preflight cannot read most
application tables or Flyway history with its restricted database role.

### Member 1 contract check

| Requested contract | Verified evidence | Status |
|---|---|---|
| Transaction entity and repository | No transaction entity/repository exists in the inspected backend source. `Dispute` stores `transactionId` as a string. The historical handover documents dispute CRUD and draft schema work, not a transaction persistence implementation. | Pending |
| Transaction lookup service/API | No transaction service, transaction lookup method, or transaction API was found in the backend source. `TransactionEligibility` remains an interface scaffold, not a lookup implementation. The handover does not provide an external service contract. | Pending |
| Transaction-to-customer ownership mapping | The existing dispute creation flow resolves a `Customer` from the authenticated account email. No mapping from a transaction record to its owner or authenticated customer was found. | Pending |
| Authoritative transaction posting date | No transaction posting-date field or source is mapped in the backend. Draft `occurred_at` does not establish posting-date semantics. | Pending |
| Eligibility lookup contract | The only backend boundary found is the inactive `TransactionEligibility.validate(DisputeRequest, WorkflowActor)` scaffold. No implementation, field contract, or typed lookup outcomes were found. | Pending |
| Reference-number generation responsibility | Current API requires `referenceNo`, and the service checks uniqueness; the historical handover confirms duplicate-reference handling. Neither identifies who generates the reference number or defines a generation contract. | Pending |

### Member 2 contract check

| Requested contract | Verified evidence | Status |
|---|---|---|
| Confirmed database relationships | The sanitized preflight reports catalog evidence for public application relations, including `transactions`, `status_history`, and `audit_events`; it reports `disputes` relationship columns and foreign keys. However, the read-only role can SELECT only `public.disputes` among the listed application tables, and catalog visibility is incomplete. This does not provide a complete verified schema contract or Member 2 confirmation. | Partially evidenced; contract Pending |
| Migration application status | The historical handover said migrations were unapplied at that handover. The later preflight found `public.flyway_schema_history` but SELECT was denied, so versions and success states are unknown. Do not infer which migrations ran from table existence or draft SQL. | Pending / unverified |
| Status-history entity/repository | No status-history entity, repository, or writer exists in the inspected Java source. The `DisputeStatusHistory` type is an interface scaffold. The preflight reports a `status_history` relation in catalog metadata, but the role could not inspect its contents or schema. | Pending |
| Audit persistence mechanism | No Java audit entity, repository, or writer was found. The preflight reports `audit_events` in catalog metadata, but provides no accessible schema or persistence contract for it. | Pending |
| Authenticated email-to-user-ID mapping | Current authentication uses an email principal. `AppUser` has an ID, and `AppUserRepository.findByEmailIgnoreCase` can retrieve an app user by email; no Member 2 confirmation establishes this as the approved actor-history mapping, and no workflow history writer uses it. | Pending |
| Atomic status/history persistence | The active service saves status without writing history. There is no Java history adapter or observable shared transaction behavior to verify. | Pending |
| Duplicate-open database protection | Current source verifies uniqueness of `referenceNo` only. No duplicate-open query or constraint contract was found. The restricted preflight cannot establish an absent constraint on unreadable relations. | Pending |

These database observations update the evidence picture but do not establish
that V2 (or another migration) was applied, that proposed tables have the
drafted schema, or that a Member 2 persistence implementation is available.
The restricted database role must not be used to infer missing objects from
lack of SELECT visibility.

### Stage 11 regression baseline

The latest backend Surefire reports, generated by
`.\mvnw.cmd test` from `backend`, report **67 tests run, 67 passed, 0 failures,
0 errors, 0 skipped**. Per-class counts are 4 `AuthControllerTest`, 5
`AuthServiceTest`, 29 `DisputeControllerTest`, 9 `DisputeSecurityTest`, 17
`DisputeServiceTest`, and 3 `WorkflowActorTest`. Build output reported
`BUILD SUCCESS`; two private-feed metadata requests returned HTTP 401 warnings
but did not prevent the test run. This extends the Stage 9A baseline of 63
passing tests by four executions. It verifies the current suite, not workflow
integration or database deployment.

### Stage 12 readiness

- **Ready for functional workflow implementation:** None. No requested
  transaction or persistence contract was confirmed, and business-rule
  approvals remain pending.
- **Safe existing behavior to preserve:** Current dispute routes, session
  authentication, authorization, CSRF, duplicate-reference handling, and the
  67-test regression baseline.
- **Member 1 blocked:** Transaction lookup/entity/API, transaction ownership,
  authoritative posting date, eligibility integration outcomes, and reference
  generation responsibility remain unanswered.
- **Member 2 blocked:** Approved schema/persistence ownership, migration
  history, history/audit Java integration, actor mapping, atomicity, and
  duplicate-open protection remain unanswered or unverified.
- **Approval blocked:** Eligibility criteria, duplicate-open semantics,
  transition matrix, role rules, rejection/closure/reopening behavior, and
  related error/retention decisions remain pending mentor/team approval.

### Next actions

1. Ask Member 1 to complete the contract checklist with existing code/API
   references, especially transaction lookup, ownership, posting date,
   eligibility outcomes, and reference-number generation ownership.
2. Ask Member 2 to confirm the persistence owner and schema using evidence
   accessible to the responsible team, including migration history,
   status-history/audit contracts, actor mapping, atomicity, and duplicate
   protection. Do not change database permissions or run migrations as part of
   this review.
3. Obtain formal mentor/team decisions for business rules before defining
   workflow expectations or activating the scaffold.
4. Preserve the current API/security behavior and rerun the backend suite
   after any later approved integration.

## Stage 13 – Business Rule Approval Review

### Review scope and evidence rule

This review searched the integration contract, response tracker, test
readiness document, team integration matrix, database schema review, historical
Member 1 handover, and sanitized Neon preflight report, and compared the
relevant findings with the current source and tests. No explicit mentor/team
approval or completed business-rule decision record was found. All business
rule classifications below describe the approval evidence, not whether code
currently performs an operation.

Classification meanings:

- **Confirmed** — explicit mentor/team approval or authoritative approved
  documentation exists.
- **Partially Confirmed** — part of the detail is established, but the
  business rule is not complete.
- **Proposed Only** — a problem-statement suggestion, scaffold, or draft
  schema suggests the topic; it is not approved.
- **Pending** — no reliable answer/approval was found.
- **Conflicting** — sources disagree on the same asserted rule.

**No workflow business rule is classified Confirmed.** Current Java behavior,
including the `DisputeStatus` enum and route-level authorities, is recorded as
an implementation fact only and is not approval.

### A. Dispute lifecycle

| Decision to confirm | Approval status | Evidence | Responsible for confirmation | Implementation impact / question |
|---|---|---|---|---|
| Final status list | Pending | [TEAM_INTEGRATION.md](TEAM_INTEGRATION.md), “Dispute Workflow” row, lists the current code statuses; [DisputeStatus.java](../src/main/java/com/virtusa/dispute/entity/DisputeStatus.java) contains `OPEN`, `UNDER_REVIEW`, `RESOLVED`, `REJECTED`. Neither document approves them as the final lifecycle. | Mentor/team | Confirm whether these are final and whether additional statuses are required before policy or API validation is implemented. |
| Meaning and entry/exit criteria for each status | Pending | [MEMBER5_INTEGRATION_CONTRACT.md](MEMBER5_INTEGRATION_CONTRACT.md), “Team/mentor workflow approvals”; no definitions or approved criteria recorded. | Mentor/team | Define each status, its meaning, and the event/conditions for entering and leaving it; otherwise no correct transition tests can be specified. |
| Initial status: `OPEN` or `SUBMITTED` | Partially Confirmed | Current code initializes disputes as `OPEN` in [Dispute.java](../src/main/java/com/virtusa/dispute/entity/Dispute.java); [DisputeServiceTest.java](../src/test/java/com/virtusa/dispute/service/DisputeServiceTest.java), `createDisputeSavesNewDispute`, asserts that current behavior. No approval says this is the intended final initial status or rules out `SUBMITTED`. | Mentor/team | Confirm whether current behavior should remain or be changed; do not treat the test as policy approval. |
| Whether `RESOLVED`, `REJECTED`, and `CLOSED` are separate states | Pending | Current enum has `RESOLVED` and `REJECTED`, but not `CLOSED`; [TEAM_INTEGRATION.md](TEAM_INTEGRATION.md), “Dispute Workflow” row, says closure semantics need approval. | Mentor/team | Decide if `CLOSED` is a distinct state and define its relationship to resolved/rejected; affects status enum, API compatibility, and persistence. |
| Whether `MERCHANT_RESPONSE_PENDING` is required | Proposed Only | [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md), “Proposed V2 data dictionary” and V2 discussion, describes a draft `merchant_responses` table, not a workflow status or approved process. | Mentor/team; Member 3 for merchant-response integration if applicable | Decide whether this is a status, a separate response record, or out of scope. Do not infer it from a draft table. |
| Whether a closed case may be reopened | Pending | [MEMBER5_INTEGRATION_CONTRACT.md](MEMBER5_INTEGRATION_CONTRACT.md), “Team/mentor workflow approvals,” explicitly leaves reopening undecided. | Mentor/team | Confirm whether reopening is permitted and the qualifying case states; blocks terminal-state policy and tests. |
| Whether resolved or rejected cases may be reopened | Pending | Same evidence as above; no separate rule or approval found. | Mentor/team | Confirm separately for resolved and rejected cases, including whether reopening differs from reopening a closed case. |

### B. Transition permissions

| Decision to confirm | Approval status | Evidence | Responsible for confirmation | Implementation impact / question |
|---|---|---|---|---|
| Allowed status transitions | Pending | [MEMBER5_INTEGRATION_CONTRACT.md](MEMBER5_INTEGRATION_CONTRACT.md), “Team/mentor workflow approvals”; [DisputeTransitionPolicy.java](../src/main/java/com/virtusa/dispute/workflow/DisputeTransitionPolicy.java) is an interface only. | Mentor/team | Supply the complete directed transition matrix, including same-status handling; no transition policy can be safely implemented without it. |
| Role allowed for each transition | Partially Confirmed | [SecurityConfig.java](../src/main/java/com/virtusa/dispute/auth/security/SecurityConfig.java) permits analyst/admin PUT/PATCH and admin DELETE at route level. [DisputeSecurityTest.java](../src/test/java/com/virtusa/dispute/security/DisputeSecurityTest.java) verifies selected route authorization. These are existing access controls, not transition-specific approvals. | Mentor/team; preserve current security owner/configuration | Confirm role permissions per transition without weakening route authorization, session authentication, or CSRF. |
| Whether analysts can reject cases | Partially Confirmed | Existing analyst role may call status PUT/PATCH; `REJECTED` is a current enum value. No transition-specific approval or rejection rule is recorded. | Mentor/team | Confirm whether analyst rejection is allowed, and any reason/evidence or review requirements. |
| Whether analysts can resolve cases | Partially Confirmed | Existing analyst role may call status PUT/PATCH; `RESOLVED` is a current enum value. No transition-specific approval is recorded. | Mentor/team | Confirm whether analyst resolution is allowed and any required conditions. |
| Transitions requiring supervisor approval | Pending | No approved supervisor rule or supervisor role mapping was found in the reviewed documents or security code. | Mentor/team | Identify exact transitions, approval evidence, and enforcement expectations before implementing. |
| Whether administrators have supervisor permissions | Pending | [SecurityConfig.java](../src/main/java/com/virtusa/dispute/auth/security/SecurityConfig.java) includes `ADMIN` in status-update routes, but does not define a supervisor role or equivalent approval authority. | Mentor/team | Explicitly decide whether ADMIN implies supervisor approval; route access must not be interpreted as that business permission. |

### C. Duplicate dispute rules

| Decision to confirm | Approval status | Evidence | Responsible for confirmation | Implementation impact / question |
|---|---|---|---|---|
| Definition and matching key for a duplicate dispute | Pending | [MEMBER5_INTEGRATION_CONTRACT.md](MEMBER5_INTEGRATION_CONTRACT.md), “Duplicate-dispute coordination,” lists unresolved identity questions. Existing service checks only duplicate `referenceNo`. | Mentor/team, with Member 1 for canonical transaction identity | Decide whether matching uses transaction ID, canonical transaction record, customer, or a combination; blocks query and API design. |
| Whether only one open dispute per transaction is allowed | Pending | [MEMBER5_CONTRACT_RESPONSE_TRACKER.md](MEMBER5_CONTRACT_RESPONSE_TRACKER.md), duplicate tracker rows; no approved open-status set or duplicate-open behavior. | Mentor/team | Explicitly approve or reject the one-open-case rule and define “open.” |
| Whether rejected cases permit resubmission | Pending | No resubmission rule or status classification found; integration contract leaves closed/rejected semantics open. | Mentor/team | Decide whether a rejection permits a new case and any conditions; affects duplicate query and customer portal messaging. |
| Whether closed cases permit resubmission | Pending | [MEMBER5_INTEGRATION_CONTRACT.md](MEMBER5_INTEGRATION_CONTRACT.md), duplicate-dispute questions, asks whether a new dispute can be filed after closure. | Mentor/team | Define “closed” and resubmission behavior; blocks duplicate checks. |
| Handling repeated submissions | Partially Confirmed | Existing reference-number collision is detected and returns a conflict through `DuplicateReferenceException`; [DisputeServiceTest.java](../src/test/java/com/virtusa/dispute/service/DisputeServiceTest.java), duplicate-reference tests. This does not define retries, same transaction with new reference, idempotency, or duplicate-open behavior. | Mentor/team; Member 1 if reference generation/API affects retries | Define repeated-request behavior and public response separately from existing reference uniqueness. |
| Database-level duplicate-open enforcement | Proposed Only | [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md), V2 schema is explicitly a draft; [NEON_FRESH_PREFLIGHT.md](NEON_FRESH_PREFLIGHT.md) reports restricted catalog evidence but does not provide complete schema visibility or an approved constraint. | Mentor/team for rule; Member 2 for persistence design | Decide race-safety needs after semantics are approved. Do not add a constraint or infer one from metadata. |

### D. Transaction eligibility

| Decision to confirm | Approval status | Evidence | Responsible for confirmation | Implementation impact / question |
|---|---|---|---|---|
| Whether the 120-day filing rule is approved | Proposed Only | Stage 9G problem-summary context mentioned a 120-day criterion, but no explicit mentor/team approval or authoritative policy source is recorded in the reviewed documents. | Mentor/team | Confirm whether the rule applies, its scope, and exceptions; do not implement from an unapproved prompt summary. |
| Authoritative transaction posting date and 120-day boundary semantics | Pending | [MEMBER5_INTEGRATION_CONTRACT.md](MEMBER5_INTEGRATION_CONTRACT.md), transaction integration section, states there is no mapped date and `occurred_at` is not established as posting date. No boundary/time-zone rule is approved. | Member 1 for actual source/field; mentor/team for policy semantics | Identify authoritative date field, inclusivity, timezone, and time source before eligibility tests. |
| Transaction ownership must match authenticated customer | Pending | Current `DisputeService.createDispute` associates a dispute with the customer resolved from authenticated email, but no transaction-owner check exists; integration contract asks for transaction ownership mapping. | Member 1 for transaction ownership contract; mentor/team for required policy | Confirm authoritative owner mapping and whether mismatch rejects, hides, or otherwise handles the request. |
| Missing transaction behavior | Pending | No transaction lookup exists in backend Java; `TransactionEligibility` is an interface scaffold. | Member 1 for lookup failure contract; mentor/team for user-visible behavior | Define missing/not-found response and avoid pretending a lookup succeeded. |
| Ineligible transaction behavior | Pending | No criteria or eligibility implementation exists; workflow exception types are scaffolding only. | Mentor/team for criteria and response; Member 1 for lookup outcomes | Define eligibility inputs, criteria and response/error contract before implementation. |

### E. Provisional credit

| Decision to confirm | Approval status | Evidence | Responsible for confirmation | Implementation impact / question |
|---|---|---|---|---|
| Provisional-credit eligibility criteria | Proposed Only | Stage 9G problem-summary context mentions provisional credit, but no policy approval or implemented API is documented. | Mentor/team; Member 1 for transaction capabilities if needed | Define eligibility conditions and whether this project is expected to model an actual credit or a simulated state only. |
| Who may request provisional credit | Pending | No approved role/permission or request flow found in the reviewed documents or security configuration. | Mentor/team | Define requester role and whether customer, analyst, or another actor initiates it. |
| Who may approve provisional credit | Pending | No approval authority or supervisor mapping found. | Mentor/team | Define approver role, separation of duties, and required evidence. |
| Required time limit | Pending | No specific provisional-credit deadline or approved clock/calendar interpretation was found in the reviewed materials. | Mentor/team; Member 6 for SLA/calendar conventions if shared | Confirm whether a limit applies and define its start point and business-day calendar. |
| Credit reversal conditions | Proposed Only | Problem-summary context mentions reversal, but no triggers, timing, actor, or outcome are approved or implemented. | Mentor/team; Member 1/2 for external/payment and persistence implications | Define triggering outcomes and reversal handling; block runtime behavior until decided. |
| Current implementation scope versus simulation | Pending | No approved integration contract, credit/payment API, or simulated-credit specification was found. | Mentor/team | Decide whether this is in scope, simulated only, or excluded; avoid representing a real financial operation. |

### F. SLA and escalation

| Decision to confirm | Approval status | Evidence | Responsible for confirmation | Implementation impact / question |
|---|---|---|---|---|
| SLA start point | Pending | [TEAM_INTEGRATION.md](TEAM_INTEGRATION.md), Reports/SLA row, says there is no SLA contract or due-date behavior. | Member 6 and mentor/team | Specify which event starts the clock, including whether intake, validation, or assignment matters. |
| Deadline calculation and business-day/calendar-day interpretation | Pending | Same Reports/SLA row; no calendar, holiday, pause, or deadline calculation is specified. | Member 6 and mentor/team | Define timezone, weekends/holidays, pauses, and boundary handling; otherwise no reliable deadline test is possible. |
| Near-breach warning threshold | Pending | [TEAM_INTEGRATION.md](TEAM_INTEGRATION.md), Reports/SLA row, says no SLA contract exists; no warning threshold or trigger semantics were found. | Member 6 and mentor/team | Define the threshold and whether “days” means business or calendar days. |
| Escalation rules and responsible roles | Pending | No escalation state, recipient, or role mapping is documented. | Member 6 and mentor/team | Define trigger, escalation path, responsible roles, and whether escalation changes a case state. |
| Automatic notification expectations | Pending | [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) describes draft notification tables only; [TEAM_INTEGRATION.md](TEAM_INTEGRATION.md) says notification/reporting contracts remain incomplete. | Member 6 and mentor/team; Member 2 for persistence contract | Decide notification events, recipients, delivery channel, retries, and persistence before implementation. |

### G. Other workflow rules

| Decision to confirm | Approval status | Evidence | Responsible for confirmation | Implementation impact / question |
|---|---|---|---|---|
| Required rejection reason and allowed values | Pending | Current status request accepts only a status; [TEAM_INTEGRATION.md](TEAM_INTEGRATION.md), workflow decisions, says reason requirements remain undecided. | Mentor/team | Decide whether a reason is mandatory, its allowed form, and public API/storage behavior. |
| Required closure reason | Pending | `CLOSED` is not a current enum value and closure requirements are not defined in the integration contract. | Mentor/team | Define whether closure exists and whether it requires a reason; affects API and persistence contracts. |
| Merchant response handling | Proposed Only | [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md), proposed V2 includes `merchant_responses`; no Java entity/API or approved response lifecycle was found. | Mentor/team; Member 3 for analyst-facing integration; Member 2 for persistence | Confirm whether responses are in scope, their actor/fields/status effects, and storage owner. |
| Chargeback stage requirements | Pending | No approved chargeback-stage list or card-network integration contract found in reviewed documents. | Mentor/team; Member 1 if an external integration is intended | Specify required stages, evidence and outcomes; otherwise keep out of workflow implementation. |
| Write-off approval limit and supervisor approval | Pending | Problem-summary context mentions write-off supervisor approval, but no amount/limit or authoritative approved policy was found. | Mentor/team | Provide exact limit, currency/amount interpretation, approver, and audit requirements before testing or implementation. |
| Required audit events | Proposed Only | [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md), proposed V2 `audit_events`; tracker Stage 12 notes no Java audit writer and preflight cannot verify complete schema. Draft storage is not approval of audit scope. | Mentor/team for audit scope; Member 2 for persistence contract | Define which actions/events are audited, actor, retention, read access and failure behavior; no audit claim is currently supported. |
| Required status-history fields | Proposed Only | V2 draft in [MEMBER5_INTEGRATION_CONTRACT.md](MEMBER5_INTEGRATION_CONTRACT.md), “Status history — Member 2,” proposes dispute/status/actor/time fields but does not settle reason or prove deployment. | Member 2 for persistence contract; mentor/team for business fields | Approve exact fields, actor mapping, timestamp source, reason/comment requirements, and retention before creating a writer. |

### Conflicts and evidence limitations

- **Lifecycle facts versus policy:** the code enum has four values and new
  disputes currently start as `OPEN`; this is not conflicting approval
  evidence, only observed runtime behavior. The final approved status list and
  meanings remain Pending.
- **Migration/deployment evidence:** [MEMBER_1_HANDOVER.md](MEMBER_1_HANDOVER.md)
  is explicitly historical and says migrations were not applied at that time.
  [NEON_FRESH_PREFLIGHT.md](NEON_FRESH_PREFLIGHT.md) later reports some
  database relations in catalog metadata but states Flyway history is
  inaccessible and only `public.disputes` was SELECT-visible to its restricted
  role. [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) says migration state remains
  unresolved. This is a difference in evidence scope/time, not proof that a
  particular migration was applied. Do not mark the schema deployed or derive
  workflow approval from either artifact.
- **Status permissions:** existing security tests/configuration demonstrate
  route access, not which status transition each role is authorized to perform.
  There is no approved supervisor role contract.
- **Test baseline:** Stage 11's 67 passing executions validate existing
  regressions only. Passing tests do not approve business rules.

### Final readiness summary

- **Confirmed business-rule approvals:** None found.
- **Partially confirmed implementation facts:** Current status enum and
  initial `OPEN`; analyst/admin route-level status access; duplicate
  `referenceNo` conflict handling. These do not confirm final lifecycle,
  transition or duplicate-open policy.
- **Proposed only:** 120-day eligibility, provisional-credit eligibility and
  reversal topics, merchant-response artifacts, draft audit and status-history
  structures. None is approved by the evidence reviewed.
- **Pending:** All remaining lifecycle, transition, duplicate, transaction,
  credit, SLA, escalation, reason, chargeback, write-off and audit decisions
  listed above.
- **Implementation readiness:** **Not ready.** Do not activate workflow
  scaffolding or implement policy behavior until mentor/team decisions are
  explicit and Member 1/2 technical contracts are verified. Preserve the
  current API behavior, session authentication, authorization, CSRF, and
  Stage 11's 67-test passing baseline.

### Copy-ready mentor/team approval request

> Hi, I’m preparing Member 5’s dispute-workflow implementation and need the
> approved business rules before coding. Could you please confirm the final
> dispute statuses and meanings, initial status, allowed transitions and role
> permissions (including supervisor/admin authority and reopening), duplicate
> definition/resubmission behavior, and whether the 120-day eligibility rule
> applies? Please also confirm the authoritative transaction posting date and
> mismatch/not-found behavior; provisional-credit scope, eligibility, timing
> and reversal; SLA start/calendar/warning/escalation/notifications; required
> rejection/closure reasons; merchant/chargeback stages; write-off limit and
> approver; and required audit/history events and fields. Please identify which
> items are approved, proposed, or out of scope, and share the decision record
> or source reference. I have not treated the current code or draft migrations
> as approval and have not activated workflow behavior.

## Stage 14 – Response Collection and Approval Reconciliation

### Response search result

No new explicit response from the mentor/project guide, Member 1, or Member 2
was found in the reviewed project documentation. No teammate response text
was supplied separately for this stage. The available handover and status
documents remain implementation snapshots or gap reports, not a response to
the requested Member 5 contract checklist.

The latest evidence available for this review includes the sanitized
[NEON_FRESH_PREFLIGHT.md](NEON_FRESH_PREFLIGHT.md), updated
2026-12-11. It reports catalog metadata for application relations, but no
SELECT access to those tables except `public.disputes`, no accessible
Flyway-history rows, and no transaction/history/audit Java implementation.
This improves the evidence about relation existence but does not constitute a
Member 2 response or establish an approved, deployed persistence contract.

### Member 1 contract reconciliation

| Requirement | Previous status | New evidence and source | Stage 14 status | Remaining question | Implementation impact |
|---|---|---|---|---|---|
| Transaction entity and repository | Pending | No transaction entity or repository is present in backend Java; [TransactionEligibility.java](../src/main/java/com/virtusa/dispute/workflow/TransactionEligibility.java) is only an interface. The preflight reports `transactions` in catalog metadata, but the restricted role cannot SELECT it and there is no Java mapping. | PARTIALLY CONFIRMED | Does Member 1 own an entity/repository in another module, or does this remain a database-only relation? Which approved module owns access? | No direct entity/repository lookup may be implemented or assumed. |
| Transaction lookup service/API | Pending | [API_GAP_ANALYSIS.md](../../docs/API_GAP_ANALYSIS.md), “Transactions,” says list/get APIs are missing. No lookup service/API or concrete lookup method was found in the backend. No new handover/response supplies a contract. | PENDING | Provide owner, method/route, request/response, identifier mapping, availability and error behavior. | Blocks integration with an authoritative transaction source. |
| Transaction ownership validation | Pending | [DisputeService.java](../src/main/java/com/virtusa/dispute/service/DisputeService.java) resolves the dispute customer from the authenticated email; it does not validate transaction ownership. The preflight's reported relationship metadata does not establish an ownership-validation method or contract. | PENDING | Identify the transaction owner field, trusted customer mapping, and behavior for absent/mismatched owners. | Blocks safe enforcement of customer ownership against the transaction record. |
| Authoritative transaction posting date | Pending | [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md), Proposed V2 data dictionary, proposes `transactions.occurred_at`; [MEMBER5_INTEGRATION_CONTRACT.md](MEMBER5_INTEGRATION_CONTRACT.md), “Transaction integration,” explicitly says that name is not proof of posting-date semantics. No response identifies a posting-date source. | PENDING | Name the authoritative field/source and its timezone, precision, and semantics. | Blocks any date-based eligibility assertion or implementation. |
| Eligibility lookup method and error behavior | Pending | Only `TransactionEligibility.validate(DisputeRequest, WorkflowActor)` exists as a scaffold. No concrete lookup adapter, typed outcomes, or teammate error contract was found. | PENDING | Confirm reuse boundary, handling of unavailable/missing/ineligible transactions, and approved policy inputs. | Blocks eligibility behavior and public error mapping. |
| Reference-number generation responsibility | Pending | [DisputeRequest.java](../src/main/java/com/virtusa/dispute/dto/DisputeRequest.java) requires `referenceNo`; [DisputeService.java](../src/main/java/com/virtusa/dispute/service/DisputeService.java) checks uniqueness but does not generate it. No response names a generator/owner. | PENDING | Confirm whether the customer/client, Member 1 backend, or another approved service generates the value, and whether the existing request contract changes. | Blocks coordination of reference generation; preserve current API for now. |
| Reusable service methods and integration boundaries | Pending | No Member 1 service/API implementation was found in backend Java. The only proposed eligibility boundary is the unregistered scaffold interface. | PENDING | Provide concrete reusable method signatures and identify whether invocation is local, remote, or through another module. | Blocks a non-duplicative adapter and dependency-injection design. |

### Member 2 contract reconciliation

| Requirement | Previous status | New evidence and source | Stage 14 status | Remaining question | Implementation impact |
|---|---|---|---|---|---|
| Actual database relationships | Partially evidenced; contract pending | [NEON_FRESH_PREFLIGHT.md](NEON_FRESH_PREFLIGHT.md), “Verified focused findings,” reports application relation names and reports `disputes` foreign-key metadata including `transaction_record_id` to `transactions(id)`. Most tables are not SELECT-visible and no full relation/column privilege matrix was supplied. [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md), Proposed V2 data dictionary, remains a draft description. | PARTIALLY CONFIRMED | Member 2 must verify the complete relationship/column contract through an authorized schema review and confirm the canonical transaction/customer relation. | Do not add mappings or rely on inferred fields/relationships. |
| Applied migration status | Pending / unverified | [MEMBER_1_HANDOVER.md](MEMBER_1_HANDOVER.md), “Migration status,” records no migrations applied at that historical handover. [TEAM_INTEGRATION.md](TEAM_INTEGRATION.md), “Status,” and the opening of [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) say V1-V4 were not run. In contrast, the later preflight reports existing objects matching parts of V2-V4, and reports `public.flyway_schema_history` exists, but Flyway SELECT is denied and versions/statuses are unknown. | CONFLICTING | Member 2/database owner must determine current migration history and reconcile pre-existing objects versus migration-created objects. No one should infer migration success from object presence. | Blocks database integration, migrations, and any assertion that proposed history/audit/transaction schema is deployed. |
| Status-history entity/repository | Pending | No status-history entity, repository, or writer exists in backend Java; `DisputeStatusHistory` is an interface scaffold. The preflight reports a `status_history` relation in catalog metadata, but it is not SELECT-visible to the restricted role. | PARTIALLY CONFIRMED | Confirm schema, entity/repository owner, accessible fields, write contract, and whether this relation is the approved runtime store. | Relation metadata alone is not enough to implement or test persisted history. |
| Audit-event persistence mechanism | Pending | No audit entity/repository/writer exists in backend Java. Preflight reports `audit_events` in catalog metadata without SELECT access. Draft V2 describes a possible shape only. | PARTIALLY CONFIRMED | Confirm whether a writer exists elsewhere and the approved mechanism, fields, access and retention. | Do not claim audit coverage or create a duplicate writer/table. |
| Authenticated email-to-user-ID mapping | Pending | [AppUserRepository.java](../src/main/java/com/virtusa/dispute/auth/repository/AppUserRepository.java) provides `findByEmailIgnoreCase`; [AppUser.java](../src/main/java/com/virtusa/dispute/auth/entity/AppUser.java) has an ID. There is no workflow history consumer or Member 2 confirmation that this lookup is the approved actor mapping. | PARTIALLY CONFIRMED | Confirm the canonical identity mapping and expected behavior for missing/disabled/deleted accounts and system actors. | Existing lookup may be reusable, but actor attribution is not ready to wire. |
| Required history fields | Pending | [MEMBER5_INTEGRATION_CONTRACT.md](MEMBER5_INTEGRATION_CONTRACT.md), “Status history — Member 2,” and [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md), Proposed V2 data dictionary, propose dispute/from-status/to-status/actor/time fields. Preflight cannot read the table definition. No response confirms the draft or reason/comment requirements. | PROPOSED ONLY | Confirm exact fields, actor/time source, reason/comment need, create-event recording, and retention. | Blocks history adapter and any reason-bearing API design. |
| Atomic status and history persistence | Pending | [DisputeService.java](../src/main/java/com/virtusa/dispute/service/DisputeService.java) saves status without history. `DisputeWorkflowService` is inactive scaffolding and no history writer/transaction behavior exists to verify. | PENDING | Confirm transaction manager, writer participation, and rollback expectation with Member 2. | Blocks safe workflow activation and real database rollback tests. |
| Duplicate-open database protection | Pending | [DisputeRepository.java](../src/main/java/com/virtusa/dispute/repository/DisputeRepository.java) supports duplicate reference-number checks only. The preflight does not establish an open-dispute constraint, and the duplicate identity/open statuses remain unapproved. | PENDING | After mentor/team defines duplicate semantics, Member 2 must confirm the race-safe persistence mechanism and whether an approved schema change is needed. | Blocks concurrency-safe duplicate-open implementation and integration testing. |

### Mentor/team business-rule reconciliation

No new mentor/team decision record or explicit approval was located. The
current code, proposed schema, preflight catalog output, and problem-summary
topics are not formal approval.

| Rule group | Stage 14 status | Evidence and unresolved decision |
|---|---|---|
| Final dispute statuses and meanings | PENDING | `DisputeStatus` currently has `OPEN`, `UNDER_REVIEW`, `RESOLVED`, `REJECTED`; [TEAM_INTEGRATION.md](TEAM_INTEGRATION.md), Dispute Workflow row, treats the lifecycle as requiring approval. Confirm final set and definitions. |
| Initial status | PARTIALLY CONFIRMED | `Dispute` currently initializes to `OPEN`, and existing tests verify that behavior. No approval establishes `OPEN` as final policy or rules out `SUBMITTED`. |
| Allowed status transitions and same-status behavior | PENDING | No approved transition matrix found; `DisputeTransitionPolicy` is an interface only. Provide the full matrix including same-status handling. |
| Role permissions for each transition | PARTIALLY CONFIRMED | `SecurityConfig` permits analyst/admin status routes and existing tests cover selected role access. This is route authorization, not a per-transition policy. Confirm transition-level permissions. |
| Supervisor approval, administrator equivalence, and reopening | PENDING | No supervisor role/approval mapping or reopening decision found. Specify eligible prior states, approver, reason/evidence, and audit requirements. |
| Duplicate definition, open statuses, and resubmission | PENDING | Only duplicate `referenceNo` is implemented. No approved transaction matching key, status set, rejection/closure resubmission rule, idempotency, or public response exists. |
| 120-day eligibility rule | PROPOSED ONLY | [MEMBER5_TEST_READINESS.md](MEMBER5_TEST_READINESS.md), “Blocked future workflow scenarios,” says the 120-day rule requires an authoritative posting date and approval. No explicit mentor/team approval was found. Confirm whether the rule applies, boundary, exceptions, and clock semantics. |
| Provisional-credit eligibility, authority, timing, and reversal | PROPOSED ONLY | The test-readiness document lists provisional-credit cases as blocked pending criteria, trigger, calendar, transaction integration and reversal details. No approved credit contract or implemented payment operation exists. Confirm scope (real, simulated, or excluded) and all conditions. |
| SLA start, deadline, warning, escalation, notifications | PENDING | [TEAM_INTEGRATION.md](TEAM_INTEGRATION.md), Reports/SLA row, says no SLA contract or due-date behavior is specified. The test-readiness document references a two-day warning as a supplied problem-summary topic, not approval. Confirm clock, business calendar, warning, escalation owner and notifications. |
| Merchant responses and chargeback stages | PROPOSED ONLY for merchant-response storage; PENDING for chargeback rules | Draft V2 includes `merchant_responses`; no Java API/lifecycle or approved chargeback-stage list found. Decide whether in scope and specify actor, fields, status effects and stages. |
| Rejection and closure reasons | PENDING | Current status request accepts only a status; no reason requirement, allowed values, or persistence contract is approved. |
| Write-off approval limit | PENDING | No amount/limit, currency interpretation, approver, or approval evidence found. |
| Audit and status-history requirements | PROPOSED ONLY | Draft V2 tables and proposed fields exist in docs, but there is no approved event scope, Java writer, verified table schema, actor mapping, retention, or atomicity contract. |

### Conflicts and decision owners

| Conflict | Evidence A | Evidence B | Why they disagree / status | Decision owner | Work blocked |
|---|---|---|---|---|---|
| Current migration/deployment state | [MEMBER_1_HANDOVER.md](MEMBER_1_HANDOVER.md), [TEAM_INTEGRATION.md](TEAM_INTEGRATION.md), and the opening status in [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) state migrations were not run/unapplied. | Later [NEON_FRESH_PREFLIGHT.md](NEON_FRESH_PREFLIGHT.md), “Verified focused findings” and “Static comparison,” reports existing application relations and constraints resembling parts of V2-V4, plus a Flyway history table whose rows cannot be read. | Sources have different dates and evidence scope. Existing objects do not prove which migrations created them; history is inaccessible. Mark migration status **CONFLICTING**, not applied or ready. | Member 2/database owner with authorized migration-history access; mentor/team for migration approval. | History/audit/transaction persistence, production schema mapping, database integration tests, and any migration action. |
| `information_schema` versus catalog inventory | Earlier preflight text says the information-schema table list omitted application tables and Flyway history; its later focused follow-up finds those relations through `pg_catalog`, while SELECT access remains denied. | Same [NEON_FRESH_PREFLIGHT.md](NEON_FRESH_PREFLIGHT.md), “Verified focused findings,” explains catalog visibility differs from SELECT and `information_schema` visibility. | This discrepancy is explained by privileges and query source; it is not evidence that the tables are absent or fully readable. Classify relation existence as partial evidence only. | Member 2/database owner for complete schema verification. | Full relationship, history-field, and constraint verification. |
| Problem-summary workflow suggestions versus formal approval | [MEMBER5_TEST_READINESS.md](MEMBER5_TEST_READINESS.md) references 120-day eligibility, a two-day SLA warning, and provisional-credit timing as scenarios from supplied problem-summary context. | [MEMBER5_INTEGRATION_CONTRACT.md](MEMBER5_INTEGRATION_CONTRACT.md) and Stage 13 of this tracker state that business approvals are still required; no approval artifact is present. | Requirements/topics are mentioned, but no formal decision source confirms meaning, thresholds, or scope. Treat as **PROPOSED ONLY** where a suggested rule exists, otherwise **PENDING**. | Mentor/project guide and team; Member 6 for SLA details. | Eligibility, provisional-credit, SLA/escalation policies and associated tests. |

### Implementation readiness by component

| Component | Readiness | Reason / safe next action |
|---|---|---|
| Current workflow scaffolding review and documentation | PARTIALLY READY | Existing inactive interfaces can be reviewed and contract questions refined without wiring them. Do not register the service. |
| Unit/test scenario preparation that asserts no new business rule | PARTIALLY READY | Test design can continue using current behavior and synthetic data; integration expectations remain blocked. Preserve the recorded Stage 11 baseline of 67 passing executions. |
| Session actor extraction (`WorkflowActor`) | PARTIALLY READY | Existing actor conversion and tests exist. Persistence actor-ID mapping and transition permissions remain unconfirmed. |
| Transaction lookup adapter and ownership validation | BLOCKED | No Member 1 lookup contract/entity/service, ownership mapping, or posting-date source is confirmed. |
| Eligibility criteria and 120-day rule | BLOCKED | Mentor/team approval and Member 1's authoritative transaction facts are required. |
| Reference generation coordination | BLOCKED | Existing request accepts a reference number but its generator/owner is unresolved. Preserve current API. |
| Transition policy, role-per-transition checks, supervisor/reopening | BLOCKED | Requires mentor/team-approved status meanings, transition matrix, and role policy. |
| Status-history/audit writer, actor mapping, and atomicity | BLOCKED | Member 2 persistence contract and schema/migration verification are missing; business audit/history scope is also unapproved. |
| Duplicate-open detection and database protection | BLOCKED | Requires approved duplicate identity/status/resubmission semantics plus Member 2 persistence/concurrency contract. |
| Provisional credit, SLA/escalation, merchant response, chargeback, write-off behavior | BLOCKED | Required scope, criteria, roles, thresholds, storage and integrations are unapproved or unavailable. |
| Functional workflow activation or changes to existing routes | BLOCKED | Required technical contracts and business approvals are incomplete. Existing portal/API/session/authorization/CSRF behavior must remain unchanged. |

**READY:** None of the functional workflow components meet the requirement
that all necessary technical contracts and business approvals be available.
Independent documentation and test-preparation work is only partially ready.

### Recommended next action and follow-up

1. Request the concrete transaction API/service, ownership mapping, posting-date
   source, eligibility error contract, and reference-number owner from Member 1.
2. Ask Member 2/database owner to reconcile existing relation metadata with
   migration history through an authorized read-only review, and confirm the
   actual history/audit owners, fields, actor mapping, atomicity, and
   duplicate-protection design. Do not grant permissions or run migrations as
   part of this stage.
3. Ask the mentor/project guide to approve or reject the business-rule items in
   the table above, recording explicit decisions and sources before
   implementation.
4. Keep the workflow scaffold inactive and preserve current routes, session
   authentication, authorization, CSRF, existing data, and the 67-test
   Stage 11 baseline.

**Copy-ready request for missing responses (not sent):**

> Hi Member 1, please provide the existing transaction lookup owner and
> method/API contract, canonical transaction ID, ownership/customer mapping,
> authoritative posting-date field, not-found/unavailable/ineligible behavior,
> and reference-number generation owner. Please link the implementation or
> contract.
>
> Hi Member 2, please confirm the actual transaction/dispute relationships,
> migration versions and success state using authorized evidence, status
> history and audit persistence owners/fields, email-to-user-ID mapping,
> shared-transaction/rollback behavior, and whether any approved
> duplicate-open database protection exists. Catalog names alone are not
> enough; please identify the source/schema contract.
>
> Hi Mentor/Project Guide, please provide the approved or explicitly
> out-of-scope decisions for final statuses/meanings, initial status,
> transitions and role/supervisor permissions (including reopening),
> duplicate/resubmission rules, 120-day eligibility, provisional credit,
> SLA/escalation/notifications, merchant/chargeback stages, rejection/closure
> reasons, write-off limit, and audit/history requirements. Please link the
> decision record.

### Stage 14 outcome

- **New explicit responses found:** None.
- **Member 1:** No transaction integration contract confirmed; transaction
  relation metadata is partial evidence only.
- **Member 2:** Some database relation/constraint metadata is evidenced, but
  migration history is inaccessible and no Java persistence contract is
  confirmed. Migration/deployment claims conflict and require owner resolution.
- **Mentor/team:** No new workflow approval found. The business rules remain
  pending or proposed only as classified above.
- **Files changed:** Only this tracker document.
- **Runtime behavior:** Unchanged. No source, tests, dependencies, API,
  security, schema, or migration files were edited. Tests were not rerun;
  Stage 11's recorded 67 passing tests remain the baseline.
- **Functional workflow implementation:** Not ready and remains blocked.

## Stage 16 – Blueprint Technical Review

### Review evidence and findings

The Stage 15 blueprint was checked against the current backend source and
the integration documents. No new teammate or mentor responses were supplied
or found during this stage; technical implementation facts are not approval.

| Area | Verified evidence | Reconciliation / implementation impact |
|---|---|---|
| Current dispute behavior | [DisputeService.java](../src/main/java/com/virtusa/dispute/service/DisputeService.java) directly saves status updates; the create path resolves the authenticated customer. | Confirms current behavior only. It does not approve any transition. |
| Workflow scaffolding | [DisputeWorkflowService.java](../src/main/java/com/virtusa/dispute/workflow/DisputeWorkflowService.java) and workflow interfaces are not active Spring integrations. | Do not call the workflow implemented or register it as a shortcut around missing contracts. |
| Create API | [DisputeRequest.java](../src/main/java/com/virtusa/dispute/dto/DisputeRequest.java) accepts optional `customerName`; service derives the name from the authenticated customer's record. | Preserve compatibility and do not trust client-supplied customer identity fields. |
| Status API and actor | [DisputeController.java](../src/main/java/com/virtusa/dispute/controller/DisputeController.java) retains PUT/PATCH status routes but does not pass `Authentication` to the service. [WorkflowActor.java](../src/main/java/com/virtusa/dispute/workflow/WorkflowActor.java) is not wired. | Forwarding a trusted actor requires an approved integration change; actor identity must not come from request JSON. |
| Security/error handling | [SecurityConfig.java](../src/main/java/com/virtusa/dispute/auth/security/SecurityConfig.java) applies the existing session, route authorization and CSRF behavior. [GlobalExceptionHandler.java](../src/main/java/com/virtusa/dispute/exception/GlobalExceptionHandler.java) does not map workflow-specific errors. | Preserve filter-chain behavior and existing error contracts. New mappings require API decisions. |
| Persistence evidence | [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) contains draft schema details; [NEON_FRESH_PREFLIGHT.md](NEON_FRESH_PREFLIGHT.md) contains limited catalog visibility and inaccessible Flyway history. | Relation existence does not establish deployed migrations, mapped entities, writer contracts, or transaction rollback. Member 2 verification is still required. |

### Blueprint corrections

The blueprint now explicitly records the create-name derivation, lack of
controller-to-workflow actor forwarding, the distinction between route-level
and transition-level authorization, and the fact that a `@Transactional`
annotation without an active history writer does not prove atomic persistence.
No code, API, test, database, or security changes were made.

## Stage 17 – Test and Integration Preparation

The test specifications were added to
[MEMBER5_WORKFLOW_IMPLEMENTATION_BLUEPRINT.md](MEMBER5_WORKFLOW_IMPLEMENTATION_BLUEPRINT.md).
They define conditional expected results, setup, missing approvals/contracts,
and READY/PARTIALLY READY/BLOCKED status for workflow, transaction, history,
security and API cases. They are specifications only; no tests were added or
executed.

Separate integration checklists are now recorded for Member 1 (transaction
lookup, ownership, posting date, eligibility, reference generation), Member 2
(deployed schema, migration history, history/audit writer, actor mapping,
atomicity), Member 3 (customer-visible status/tracking), Member 4
(analyst/supervisor actions), and Member 6 (test/SLA coordination).
Checklists request evidence and interfaces; they do not represent responses.

### Test preparation constraints

- Preserve Stage 11's recorded 67 passing executions and the canonical
  `.\mvnw.cmd test` command. This work did not rerun tests.
- Keep current session authentication, route roles, CSRF, customer scoping,
  response DTOs and error mappings as regression constraints.
- Use mocked unit tests for approved policy decisions and isolated
  PostgreSQL integration tests for actual persistence, rollback, and
  concurrency guarantees once Member 2's contract is confirmed.
- Do not assert a transition, eligibility boundary, duplicate outcome,
  reopening rule, supervisor equivalence, or history field before its
  approval is recorded.

## Stage 18 – Final Implementation Readiness Audit

### Readiness by component

| Component/work item | Status | Evidence and remaining prerequisite |
|---|---|---|
| Documentation and test-specification maintenance | READY | Independent of runtime contracts; current stages are planning only. |
| Regression preparation for existing routes, CSRF, session auth, and scoped reads | READY | Existing behavior is in the source/test suite; avoid duplicating tests. |
| Transaction lookup, ownership and eligibility integration | BLOCKED | Member 1 has not supplied lookup/identity/date/error contracts; mentor/team eligibility decision is missing. |
| Duplicate-open detection and retry/resubmission behavior | BLOCKED | No approved duplicate definition/open-state set or retry rule; Member 2 race-safe persistence contract is absent. |
| Transition policy, same-status handling and role matrix | BLOCKED | No approved transition/status semantics or transition-specific role decision. |
| Supervisor approval and reopening | BLOCKED | No supervisor identity/equivalence or reopening approval. |
| Status-history/audit persistence and actor mapping | BLOCKED | Member 2 writer/schema/migration/actor/transaction contract remains unconfirmed. |
| Workflow error API mappings and new tracking fields/routes | BLOCKED | Requires approved public response contract and Member 3/4 compatibility review. |
| Provisional credit, SLA, merchant/chargeback and write-off logic | BLOCKED | Eligibility, scope, thresholds, owners, and persistence/notification rules remain unapproved. |
| Real-database atomicity/concurrency verification | BLOCKED | Requires authorized deployed-schema and test-database contract from Member 2. |

**Overall classification:** PARTIALLY READY for documentation and
non-duplicative regression/test preparation; **BLOCKED** for functional
workflow implementation. No first safe production-code change is established.

### Required sequence and next action

1. **First required teammate response:** Member 1 supplies the transaction
   lookup, canonical ID, ownership mapping, authoritative posting date,
   eligibility outcome/error contract, and reference-number responsibility.
   This unblocks integration design only; it does not approve business rules.
2. **First database verification:** Member 2/database owner provides
   authorized schema plus successful migration-history evidence and confirms
   the actual history/audit writer, fields, actor mapping, transaction
   manager, and rollback behavior. Do not infer this from catalog relations.
3. **First required mentor approval:** Record the status meanings/initial
   state, transition matrix, same-status result, role/supervisor permissions,
   reopening, duplicate/resubmission, and eligibility decisions. Record
   separate decisions for optional provisional-credit, SLA, merchant/
   chargeback, rejection/closure reason, write-off, and audit requirements.
4. Members 3 and 4 confirm portal/API consumption and analyst/supervisor
   action contracts; Member 6 coordinates approved test scope.
5. Only after the relevant contracts are confirmed, implement and test the
   corresponding slices in dependency order. Keep current route security,
   CSRF, API compatibility and customer data isolation.

### Regression and completion criteria

Retain the Stage 11 set covering customer create/list/detail/reference,
analyst list/status, role enforcement, session authentication, CSRF,
duplicate reference, error sanitization and actor invariants. Completion
requires the canonical backend test command to exit successfully without
regressions; approved workflow cases to have unit coverage; actual
status/history atomicity, actor mapping and any required duplicate concurrency
to be proven with isolated database integration tests; customer and analyst
portal contracts to remain compatible; and unresolved optional rules to be
explicitly out of scope. The 67 passing executions remain a recorded baseline,
not a result rerun for these documentation changes.

### Stage 16–18 outcome

- New Member 1, Member 2, or mentor responses: **None found or supplied**.
- Conflicting migration evidence remains unresolved as recorded in Stage 14:
  restricted preflight catalog visibility does not resolve inaccessible
  Flyway history or prove all draft migrations were applied.
- Documentation updated: this tracker and
  [MEMBER5_WORKFLOW_IMPLEMENTATION_BLUEPRINT.md](MEMBER5_WORKFLOW_IMPLEMENTATION_BLUEPRINT.md).
- No application code, tests, dependencies, API implementation, security,
  schema, or migration files changed; runtime behavior is unchanged.
- Functional workflow implementation remains blocked.

## Stages 28–31 — Final Integration Verification and Readiness Gate

### Stage 28 — Member 1 transaction integration verification

The current backend source, API gap analysis, Member 1 handover, database
preflight evidence, and frontend dispute form were inspected. The handover is
explicitly a historical snapshot; no new direct Member 1 response or approved
transaction contract was found.

| Question | Confirmed implementation/evidence | Teammate confirmation or approval | Result |
|---|---|---|---|
| Transaction entity, repository, service, or lookup API | No transaction Java entity/repository/service or backend lookup route exists. `TransactionEligibility` is an unimplemented workflow interface. The API gap analysis lists transaction list/detail APIs as missing. | No Member 1 implementation response or interface contract found. The preflight reports a `transactions` relation in database catalog metadata, but the inspection role cannot SELECT it. | A database relation is evidenced; reusable application lookup is not available. |
| Dispute-to-transaction association | `Dispute` stores `transactionId` as a string and has a `Customer` relationship. It has no JPA transaction relationship. Preflight metadata reports `disputes.transaction_record_id` and a foreign-key relationship to `transactions(id)`; the local V2 draft proposes that relationship. | No confirmation that the catalog relationship is the approved application mapping or that Member 1/2 may rely on it. | Database metadata suggests a relationship, but application association and reference mapping remain unverified. |
| Transaction ownership | Creation associates a dispute with the `Customer` resolved from authenticated account email. No service checks whether the selected transaction belongs to that customer. A transaction/customer database relationship is proposed in V2, but its accessible schema and application use are unverified. | No ownership contract or mismatch behavior confirmed. | Ownership validation is not implemented. |
| Official posting date | No transaction date is mapped in Java. Draft V2 uses `occurred_at`; this does not establish posting-date semantics. | No authoritative field/source, timezone, or date semantics confirmed by Member 1. | Unknown; do not use `occurred_at` as the posting date. |
| 120-day eligibility | No check or implementation exists. | No mentor/team approval of applicability, start date, inclusivity, exceptions, or time-zone semantics found. | Pending; not approved or implemented. |
| Dispute reference generation | The current customer UI generates a `DSP-...` value in `RaiseDisputePage.createReference()` and sends it in the request. Backend `DisputeRequest` requires `referenceNo`; `DisputeService` checks uniqueness and saves it but does not generate it. | No team confirmation that client-side generation is the intended/authoritative ownership contract. | Current UI generates it; responsibility for the future contract remains unconfirmed. |
| Reusable lookup/eligibility methods | No transaction lookup method is present. `TransactionEligibility.validate(request, actor)` is only a scaffold. | No method signature or response/error contract supplied. | Not available. |
| Missing, inaccessible, or ineligible transaction errors | There is no transaction lookup path to return such errors. Existing errors cover dispute validation/not-found/duplicate-reference cases, not transaction outcomes. | No transaction error contract or HTTP mapping confirmed. | Undefined; do not choose 404/403/409/422 or other behavior. |

### Stage 29 — Member 2 database integration verification

| Question | Current evidence | Verification status |
|---|---|---|
| Transaction, history, and audit relations | The sanitized read-only preflight reports catalog evidence for `transactions`, `status_history`, and `audit_events`; it also reports a `disputes.transaction_record_id` foreign key to `transactions(id)`. These relations are not SELECT-visible to the restricted role. | Relation/catalog evidence only; their complete deployed definitions and application usability are not verified. |
| Migration history | The preflight reports `public.flyway_schema_history` exists, but SELECT is denied. Migration versions, checksums, and success states are unknown. | No evidence that V1/V1.1/V2/V3/V4 ran. Do not baseline or run migrations based on relation presence. |
| Java persistence mapping | `Dispute` maps to `disputes`, including its `Customer` relationship. There is no transaction, status-history, or audit entity/repository/writer. `DisputeStatusHistory` is an interface scaffold only. | Transaction/history/audit Java integration is absent. |
| Email-to-application-user ID | Authentication uses the email principal. `AppUser` has a numeric ID and `AppUserRepository.findByEmailIgnoreCase` is available. `WorkflowActor` captures email/authorities, but no history writer uses the repository lookup. | Technically reusable lookup exists; approved actor mapping and missing/disabled-user behavior are not confirmed. |
| Status-history writes | Current `DisputeService.updateStatus` changes status and saves the dispute only. The inactive scaffold invokes the `DisputeStatusHistory` interface, but no implementation is supplied or registered. | No history writes occur in current runtime. |
| Atomic status/history updates | Current status update is transactional for the dispute save only. No active history writer exists, so shared transaction behavior and rollback cannot be demonstrated. | Unverified and not implemented. |
| Duplicate-open database protection | Current source checks unique dispute reference only. V2's draft has a non-unique transaction-record index, not a duplicate-open rule. The preflight does not verify a database-level open-dispute constraint. | No duplicate-open query/constraint is confirmed; race-safe protection is not established. |
| Audit ownership | No Java audit entity, repository, writer, or retrieval API exists. `audit_events` is only evidenced in catalog metadata and draft documentation. | Owner, write/read contract, event scope, and retention remain unconfirmed. |

The preflight is a sanitized, restricted-role report, not a Member 2 response.
It establishes catalog existence evidence but not migration deployment,
accessible schema definitions, application integration, or write capability.
The tracker and schema documents also show ownership ambiguity: the integration
contract assigns persistence questions to Member 2, while
`MEMBER_TASK_STATUS.md` assigns Member 2 the customer portal and Member 1 the
database/backend. The team must name the database/migration owner before
requesting confirmation as a Member 2 deliverable.

### Stage 30 — Mentor/team business-rule reconciliation

No new explicit mentor/project-guide approval or teammate response was found
in the current project documents. Existing code, passing tests, draft SQL,
UI behavior, and the historical Member 1 handover are implementation/evidence
only, not policy approval.

| Decision | Current approval status | Evidence / dependency |
|---|---|---|
| Complete status list and status meanings | Pending | Current enum has `OPEN`, `UNDER_REVIEW`, `RESOLVED`, `REJECTED`; mentor/team must approve the final lifecycle and meanings. |
| Permitted status transitions and same-status behavior | Pending | No approved transition matrix; mentor/team decision required. |
| Role permissions for each transition | Pending | Current route-level analyst/admin access is not transition policy; mentor/team must define action-specific roles and assignment rules. |
| Duplicate-open definition, matching key, and resubmission | Pending | Only reference-number uniqueness exists; mentor/team must define duplicates/open states/retry behavior, with database owner confirming enforcement. |
| Reopening and supervisor approval | Pending | No approved supervisor role/equivalence, reopening conditions, or reason/evidence requirements. |
| Rejection and closure reasons | Pending | Existing request accepts a general reason; no action-specific rejection/closure requirement or accepted values are approved. |
| Transaction eligibility / 120-day interpretation | Pending | No transaction source/date contract and no approved eligibility boundary or exceptions. |
| SLA calculation, alerts, and escalation | Pending | Member 6/mentor-team need to define start/stop, calendar, thresholds, escalation roles, and notifications. |
| Provisional credit and reversal | Pending | No eligibility, amount/timing, authority, simulation-versus-real scope, or reversal policy. |
| Merchant responses and chargeback stages | Pending | Draft table names are not an approved lifecycle; mentor/team and relevant API/persistence owners must define stages and effects. |
| Write-off approval | Pending | No approved threshold, currency interpretation, approver, or audit behavior. |

### Stage 31 — Consolidated implementation readiness

“Already implemented” below means current behavior only; it does not imply
workflow approval. The next safe action for each blocked item is dependency
closure, not a production-code change.

| Member 5 component | Readiness | Already implemented | Missing dependency and owner | Next safe action |
|---|---|---|---|---|
| Workflow transition validation | **BLOCKED** | Status enum and direct status-update route exist; isolated policy/service scaffolding is inactive. | Mentor/team: final statuses, meanings, transition matrix, same-status behavior, action roles and reopening policy. | Obtain a versioned decision record; then review API compatibility before implementation. |
| Transaction eligibility | **BLOCKED** | Request carries transaction ID and amount; no lookup/check exists. | Member 1/backend or named transaction owner: lookup contract, canonical ID, ownership, official posting date, outcomes. Mentor/team: criteria including any 120-day rule. | Obtain both technical contract and policy approval; do not implement against draft columns. |
| Duplicate-open-dispute prevention | **BLOCKED** | Duplicate reference-number check/unique constraint only. | Mentor/team: transaction identity, matching customer, open states and resubmission. Database owner: race-safe enforcement. | Agree semantics first, then obtain a database design/verification contract. |
| Status history and audit persistence | **BLOCKED** | Interface scaffolding exists; current status update does not write history/audit. Database catalog reports relation names only. | Named database owner (assignment needs clarification): schema/migration history, writer, fields, actor mapping, atomicity, access and retention. Mentor/team: audit scope. | Resolve owner and obtain authorized schema plus readable migration-history evidence and writer contract. |
| Authenticated actor handling | **PARTIALLY READY** | Session authentication, email principal, server-side authorities, `WorkflowActor`, and `AppUserRepository.findByEmailIgnoreCase` exist. | Database/persistence owner and mentor/team: confirm email-to-ID mapping and semantics for missing/disabled/system actors; controller forwarding still absent. | Keep identity server-derived; confirm mapping before history attribution or wiring actor into workflow. |
| Provisional credit | **BLOCKED** | No implementation or API. | Mentor/team: scope, eligibility, authority, timing, reversal, and real-versus-simulated behavior; relevant transaction/persistence owners. | Obtain a separate approved policy and integration contract; otherwise keep out of scope. |
| SLA and escalation | **BLOCKED** | No SLA clock, deadline, escalation, or notification implementation. | Member 6 with mentor/team: clock/calendar/pause/threshold/escalation/recipient rules; database owner for persistence. | Get the complete calculation and notification contract before designing code/tests. |
| DisputeIQ prioritization | **BLOCKED** | No DisputeIQ model/service/API or approved priority contract was found. | Product owner/mentor to identify scope and owner; Member 4 only if confirmed as AI/chatbot integration; Member 1/2 for data boundary. | Request ownership, criteria, explainability, data access, and API decisions; do not infer from chatbot assignment. |
| EvidenceGuard validation | **BLOCKED** | No EvidenceGuard component or evidence validation API was found; evidence tables are draft/catalog evidence only and not mapped. | Mentor/team to identify scope/owner; named database/storage owner and Member 1 for backend contract; Member 3 for analyst consumption if applicable. | Confirm whether this is in scope and assign an owner before any integration design. |
| API integration and frontend coordination | **PARTIALLY READY** | Existing create/list/detail/status APIs and session/CSRF behavior are documented; current UI creates references client-side; Member 3 report documents current dashboard integration. | Mentor/team: approved API behavior; Members 2/3: customer/analyst consumer compatibility. Member allocation is inconsistent across status docs and needs confirmation. | Preserve existing routes/contracts; agree changes with both portal owners only after policy/technical contracts are approved. |

**Gate result:** No functional workflow component is READY for production
implementation. Documentation/test preparation and preservation of the
current behavior are safe. There is no first safe production-code change.

**Remaining blockers and owners:** Member 1 or a team-designated transaction
owner must provide the transaction contract; the team must resolve who owns
database/migration/history persistence (Member 1 versus Member 2 is not
consistent across current status documents); a database owner must provide
authorized schema and migration-history evidence; mentor/team must approve
business rules; Members 2/3 must confirm frontend compatibility; Member 6
coordinates test/SLA requirements; product ownership for DisputeIQ and
EvidenceGuard must be assigned.

**Recommended next batch:** Collect and record the Member 1 transaction
contract, resolve the database-owner assignment and obtain Member 2/database
owner's authorized schema plus Flyway-history verification, then obtain the
mentor/team rule decisions. Re-run this readiness gate against those artifacts.
Do not begin production implementation until the specific feature's complete
technical and policy dependencies are confirmed.

### Stages 28–31 evidence and change record

- Reviewed current transaction-related Java source and repositories, workflow
  scaffolding, security identity mappings, request/reference generation,
  V1–V4 migration drafts, sanitized Neon preflight, API gap analysis, Member 1
  handover, team/member status records, and Member 3's final dashboard report.
- Reviewed the Member 5 integration contract, response tracker, workflow
  blueprint, test-readiness record, team integration matrix, and both
  database-schema documents.
- No direct new Member 1/Member 2 response or formal mentor/team approval was
  found. The Neon report contributes restricted catalog evidence only.
- Only this tracker was updated. No source, tests, dependencies, API/security
  configuration, frontend, schema, or migration files were changed; runtime
  behavior is unchanged.
- The recorded Stage 27 suite result remains 73/73 passing. Tests were not
  rerun because this batch made documentation-only changes.

## Stage 32 — Fresh Integration Readiness Verification

### Current repository evidence

The backend Java source, frontend source, test source, V1–V4 migration drafts,
application database configuration, current member reports, API gap analysis,
team status, integration contracts, and the latest available sanitized Neon
preflight report were rechecked. This records current repository evidence,
not new teammate or mentor approvals.

| Area | Freshly verified evidence | Evidence class / current state |
|---|---|---|
| Transaction lookup | No transaction entity, repository, service, or controller/API exists in the backend Java source. `TransactionEligibility.validate(request, actor)` remains an interface without an implementation. The frontend `TransactionsPage` remains within the illustrative UI module; the API gap analysis still identifies transaction APIs as missing. | **Not implemented.** No new Member 1 transaction contract found. |
| Transaction ownership and date | Disputes use string `transactionId`; dispute creation resolves the customer using the authenticated email but does not check transaction ownership. No transaction date is mapped. V2 proposes `occurred_at`, which is not an approved posting-date definition. | Ownership/date behavior **not implemented and not confirmed**. |
| Reference generation | `RaiseDisputePage.createReference()` generates a `DSP-...` string client-side and sends it; backend request requires it and `DisputeService` checks uniqueness, but backend does not generate references. | **Implemented current UI behavior**, but generator ownership is not formally confirmed by Member 1/team. |
| Schema and migrations | Local V1–V4 files are drafts; `spring.flyway.enabled=false` in `application.properties` and the local profile. The sanitized preflight reports catalog relation evidence and a disputes-to-transactions FK, but its restricted role cannot SELECT those tables or `flyway_schema_history`. Migration versions/checksums/success statuses remain unavailable. | **Partial catalog evidence only**; deployment and full schema contract unverified. |
| Status history and audit | No Java history/audit entities, repositories, writers, or APIs were found. `DisputeStatusHistory` remains an interface scaffold; current `DisputeService.updateStatus` only saves the dispute. | **Not implemented in runtime.** |
| Actor mapping | Session principal and `WorkflowActor` use authenticated email; `AppUserRepository.findByEmailIgnoreCase` is available. No history writer consumes that lookup and no owner has confirmed email-to-user-ID behavior. | **Technical primitive exists**, but workflow actor persistence contract unconfirmed. |
| Statuses and transitions | Backend enum has `OPEN`, `UNDER_REVIEW`, `RESOLVED`, `REJECTED`; current service directly assigns the requested enum. Newer `MEMBER3_WORKFLOW_SECURITY_REPORT.md` says its UI exposes those statuses and lacks an approved transition graph/history integration. | **Current behavior implemented/documented**, but final statuses and transitions remain unapproved. |
| Route roles | `SecurityConfig` enforces existing GET/POST/PUT/PATCH/DELETE route roles and CSRF. Member 3’s report corroborates current route behavior and notes the frontend is not the security boundary. | **Existing route authorization implemented/tested**; no per-transition permission matrix approval. |
| Duplicate disputes | Service/repository enforce duplicate `referenceNo` only. No transaction/status duplicate-open query or race-safe database rule exists in Java. | **Duplicate-open prevention not implemented or approved.** |
| SLA and provisional credit | No SLA clock/escalation or provisional-credit/reversal service/API was found. Member 6’s ownership remains reporting/SLA/QA/deployment, with workflow definitions still listed as dependencies. | **Not implemented; policy and interfaces pending.** |
| DisputeIQ and EvidenceGuard | No code, tests, or approved contract bearing either capability name was found in the scoped application source/docs. Member 4’s assigned AI chatbot is separately documented; no evidence equates that assignment to DisputeIQ or EvidenceGuard. | **No implementation or assigned integration contract verified.** |
| New team/mentor responses | Current root member status, Member 1 handover, Member 3 final/security reports, current API/team docs and workflow approval records were checked. No new Member 1/2 response or explicit mentor approval was found. Member 3’s report is implementation status, not workflow approval. | **No new explicit confirmation/approval.** |

### Stage 32 conclusion

The fresh scan does not clear the Stage 31 blockers. It adds current Member 3
compatibility evidence: preserve the existing four status values and API/UI
behavior until a formal policy and coordinated change are approved. Database
catalog evidence is not migration-history or persistence integration proof.
No new workflow behavior is approved, tested, or active.

## Stage 35 — Actor propagation and service-level role validation

The existing status-update endpoints now pass an actor derived from the
authenticated server-side principal into `DisputeService`. The service checks
for the existing Analyst or Admin authority before updating a dispute. This
does not add a transition matrix, new role, status, or banking rule. Existing
session authentication, CSRF, route authorization, request/response shapes,
and portal behavior are retained.

The Stage 35 implementation changed these five Java source/test files:

- `src/main/java/com/virtusa/dispute/controller/DisputeController.java`
- `src/main/java/com/virtusa/dispute/service/DisputeService.java`
- `src/test/java/com/virtusa/dispute/service/DisputeServiceTest.java`
- `src/test/java/com/virtusa/dispute/controller/DisputeControllerTest.java`
- `src/test/java/com/virtusa/dispute/security/DisputeSecurityTest.java`

Stage 35 validation recorded 62 focused tests passed and 75 full backend tests
passed, with no failures, errors, or skips.

## Stage 36 — Runtime validation

Runtime validation used a separate local-profile backend instance on port 8081
with an isolated in-memory H2 database and a separate Vite frontend on port
5174. Startup logs confirmed the H2 connection pool initialized and the
application started. The pre-existing backend/frontend processes were not
replaced. Docker was unavailable, so no containerized or production-database
validation was performed.

The browser flow verified Analyst login, Analyst Portal access, logout,
Customer login, Customer Portal access, Customer status-update denial, and
subsequent Analyst status update/read-back. The expected negative requests
returned HTTP 403: the Customer status PATCH and post-logout session lookup.
Those responses account for the two browser console messages saying a
resource returned 403. The browser check did not separately assert JavaScript
page-error events. The post-logout session endpoint is therefore unavailable
to the logged-out browser, and the customer remains denied from status updates.

Authenticated actor propagation and service-level Analyst/Admin authority
checks are covered through the security-filter-backed test path. Real Admin
browser validation was not possible because the local initializer has no
Admin user. No test-only credential or privilege override was introduced.

The final focused security suite passed 12 tests (0 failures, 0 errors,
0 skipped). The full backend suite passed 76 tests (0 failures, 0 errors,
0 skipped; build success). Compared with the Stage 35 baseline of 75 tests,
the suite contains one additional Admin actor-propagation regression test.
Maven emitted non-fatal private-repository metadata HTTP 401 warnings and
Mockito/JDK dynamic-agent warnings; neither affected the successful build.

### Runtime validation verdict

```yaml
environment:
  docker: UNAVAILABLE - Docker CLI was not installed
  node: AVAILABLE - v24.19.0
  playwright: AVAILABLE - Chromium installed and used
  infra-tier: FALLBACK(embedded/in-memory) - isolated local H2; deployed DB behavior remains unverified
  browser-tier: PRIMARY(Playwright) - portal and session flows exercised
startup: PASS - local-profile backend started on port 8081; Hikari connected to H2
integration: PASS - exit_code: 0, passed: 76, failed: 0, skipped: 0
e2e: PARTIAL - exit_code: 1 for the original all-flow script; its final zero-console-errors assertion counted two expected HTTP 403 responses
overall: NEEDS_SIGNOFF - focused follow-up correlated both console messages to the expected Customer PATCH and post-logout session 403s (follow-up exit_code: 0), but the complete flow was not replayed with that corrected console expectation
```

## Stage 37 — Validation record update

This section records the Stage 35 implementation and Stage 36 runtime and test
evidence while retaining earlier stage records. No production code, runtime
configuration, API contract, database schema, migration, authentication rule,
or frontend code was changed during Stages 36–38.

## Stage 38 — Remaining integration review

The current backend and team integration evidence still does not provide
confirmed contracts or implementations for transaction eligibility,
duplicate-open-dispute detection, persistent status history/audit writing,
SLA monitoring/escalation, provisional credit/reversal, EvidenceGuard, or
DisputeIQ. Transaction ownership and official posting-date semantics, schema
deployment/history, approved workflow rules, and the relevant service
interfaces remain unverified or absent. No duplicate integration or guessed
business behavior was added. These features remain blocked pending the owning
member's implementation/contract and, where applicable, explicit mentor/team
approval. The workflow scaffolding remains inactive.

## Stage 39 — Final review

Reviewed the Member 5 actor propagation and service authorization changes,
their unit/controller/security tests, the workflow actor type, and the
frontend's existing PATCH `/api/disputes/{id}/status` call. The API method,
payload, session credentials, and CSRF-header flow remain aligned with the
existing backend endpoint. Analyst and Admin actor authorities are derived
from the authenticated server-side principal; Customer status changes remain
denied. No additional production-code bug or API regression was found, and no
new workflow or banking rule was introduced.

## Stage 40 — Documentation and handover

The Stage 35–38 records above contain the implementation, runtime evidence,
warnings, validation counts, and unresolved integration dependencies. They
remain intact. The concise presentation summary is:

> "My Member 5 contribution connects the signed-in staff identity to dispute
> status updates and adds a second authorization check in the service layer.
> Analysts and administrators can use the existing status-update API, while
> customers are rejected. The existing session login, CSRF, routes, and portal
> API are preserved. I added service, controller, and security regression
> coverage. Full transition policy, transaction eligibility, history/audit,
> SLA, credits, EvidenceGuard, and DisputeIQ are not claimed as complete
> because their contracts or approved rules are still missing."

## Stage 41 — Final validation

Final validation ran from the existing project directories:

| Validation | Command | Result |
|---|---|---|
| Backend compile and complete test suite | `backend\mvnw.cmd test` | **PASS**, exit code 0; 76 tests, 0 failures, 0 errors, 0 skipped |
| Frontend production build | `frontend\npm run build` | **PASS**, exit code 0; Vite transformed 2313 modules and emitted production assets with no build errors |
| Frontend automated test suite | Not configured (`package.json` has no `test` script) | **Not run**; build success is not a frontend test result |

Maven emitted non-fatal private-feed metadata HTTP 401 and Mockito/JDK dynamic
agent warnings; the build completed successfully. The frontend build completed
in 18.22 seconds. Docker was unavailable, so no deployed-database integration
test was run. Browser validation remains partial as described in Stage 36;
the final validation did not replay the browser flows.

The application workspace has no Git metadata, so a repository diff/status
could not be used to certify the entire pre-existing worktree. This final
batch made no production source, API, security, database, migration, or
frontend source edits; it only appended this record to the tracker. The
Stage 35 source/test changes and the later Admin regression test are the
Member 5 code changes documented above; the frontend `dist` output is
generated by the requested production build.

### Member 5 handover status

Implemented and tested: session-derived `WorkflowActor` propagation from both
status-update verbs, Analyst/Admin service-level authorization, and regression
tests for role denial, actor propagation, status endpoint behavior, and CSRF.
The workflow scaffolding is still inactive and no status transition policy
was invented. Transaction eligibility and ownership, duplicate-open checks,
status-history/audit persistence, SLA/escalation, provisional credit/reversal,
EvidenceGuard, and DisputeIQ remain incomplete pending confirmed technical
contracts and/or approved business rules. No further implementation stage is
started by this handover.
