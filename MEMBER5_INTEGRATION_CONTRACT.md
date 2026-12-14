# Member 5 Integration Contract

## Purpose and evidence status

This document records the information Member 5 needs from Member 1, Member 2,
and the team/mentor before runtime workflow integration. It separates behavior
present in the current Java application from proposals in local migration
drafts. A draft table or field is not evidence that it exists in the deployed
database.

No business rules or new API behavior are approved by this document. The
existing create and status endpoints continue to use their current behavior;
the isolated workflow scaffolding is not connected to the running application.

## Transaction integration — Member 1/2

### Confirmed current-code findings

- The dispute request accepts `transactionId` and `amount`
  ([DisputeRequest.java](../src/main/java/com/virtusa/dispute/dto/DisputeRequest.java)).
- The current `Dispute` entity stores `transactionId` as a string and has a
  relationship to the existing `Customer` entity. It has no mapped transaction
  entity association or posting-date property
  ([Dispute.java](../src/main/java/com/virtusa/dispute/entity/Dispute.java)).
- The current creation flow resolves the customer using the authenticated
  account email, then assigns that customer to the dispute
  ([DisputeController.java](../src/main/java/com/virtusa/dispute/controller/DisputeController.java),
  [DisputeService.java](../src/main/java/com/virtusa/dispute/service/DisputeService.java),
  [CustomerRepository.java](../src/main/java/com/virtusa/dispute/auth/repository/CustomerRepository.java)).
- No transaction entity, repository, transaction service, or transaction API
  was found in the backend Java source. The `TransactionEligibility` type is
  workflow scaffolding only; it is not a transaction lookup implementation.

### Draft-only evidence

The local V2 migration draft proposes a `transactions` table with
`transaction_reference`, nullable `customer_id`, `amount`, `currency`,
`occurred_at`, `merchant_name`, and `created_at`; it also proposes a nullable
`transaction_record_id` on `disputes`
([V2__add_dispute_management_tables.sql](../src/main/resources/db/migration/V2__add_dispute_management_tables.sql)).
The database review states these migrations have not been executed and these
proposed transaction/history structures are not mapped by current Java entities
or APIs ([DATABASE_SCHEMA.md](DATABASE_SCHEMA.md)).

In particular, the draft name `occurred_at` does **not** establish that the
value is the official transaction posting date.

### Questions for Member 1/2

1. Is there an existing transaction service or API outside this backend module?
   If so, what is its owner, method/route, request, response, and failure
   contract?
2. What is the approved canonical transaction identifier, and how does the
   request's `transactionId` map to it?
3. Which transaction facts does Member 5 need returned to validate eligibility?
   Confirm the actual field names and types rather than assuming the draft
   columns are available.
4. Which field/source is the official posting date? Is it distinct from
   transaction occurrence or ingestion/creation timestamps?
5. How is transaction ownership tied to the authenticated customer? Which
   identifier is authoritative, and what should happen when ownership is
   missing or mismatched?
6. Once the team approves eligibility criteria, where should the check run,
   and what typed outcomes/errors should it return?

### Proposed contract — requires Member 1/2 confirmation

The isolated scaffold currently declares:

```java
void validate(DisputeRequest request, WorkflowActor actor);
```

This is a proposal for a synchronous eligibility boundary, not a confirmed
transaction lookup API or completed check. Member 1/2 should confirm whether it
needs a transaction reference plus authenticated customer identity, what
verified transaction facts are returned, and how unavailable/not-found/
ineligible outcomes are distinguished. No eligibility conditions are specified
here.

## Duplicate-dispute coordination

### Confirmed current-code findings

The current service checks whether the submitted dispute reference number
already exists and translates a database unique violation for that reference
into the existing conflict exception
([DisputeService.java](../src/main/java/com/virtusa/dispute/service/DisputeService.java),
[DisputeRepository.java](../src/main/java/com/virtusa/dispute/repository/DisputeRepository.java)).
This is not duplicate-open-dispute detection.

### Questions requiring team/mentor approval

1. What identifies the same underlying transaction: the request's string
   `transactionId`, a canonical transaction record ID, or another approved
   identifier?
2. Does duplicate matching include customer identity? If so, which trusted
   customer identifier is used?
3. Which statuses, if any, count as an open dispute? The current enum lists
   `OPEN`, `UNDER_REVIEW`, `RESOLVED`, and `REJECTED`; this document does not
   classify them.
4. May a customer submit a new dispute for a transaction after a previous case
   is closed? What constitutes closed for this rule?
5. What response should the API return for a duplicate submission, and should
   it identify or link to the existing dispute?
6. Is race-safe, database-level uniqueness required? If yes, Member 2 must
   confirm an approved schema/constraint design and migration process before
   any implementation. An application existence check alone may race under
   concurrent submissions.

No duplicate-open query, matching key, status set, or database constraint is
proposed as final behavior here.

## Status history — Member 2

### Confirmed current-code findings

- The current Java code has no mapped status-history or audit entity/repository
  and no history API. Existing status updates change the dispute status and save
  the dispute; they do not record workflow history
  ([DisputeService.java](../src/main/java/com/virtusa/dispute/service/DisputeService.java)).
- The database review describes the history/audit tables in V2 as proposals
  that are not mapped by current Java entities or APIs; the local migration
  drafts have not been executed
  ([DATABASE_SCHEMA.md](DATABASE_SCHEMA.md)).
- The V2 draft proposes `status_history` with dispute ID, nullable from-status,
  to-status, nullable `changed_by_user_id`, and `changed_at`. It does not define
  a reason field
  ([V2__add_dispute_management_tables.sql](../src/main/resources/db/migration/V2__add_dispute_management_tables.sql)).
- V2 also proposes `audit_events` with nullable actor user ID, entity type/ID,
  action, before/after state, and occurrence time. Neither proposal is
  confirmed deployed functionality.

### Questions for Member 2

1. Which existing table or approved persistence mechanism should store status
   history? Is it present in the target database, and has its schema been
   verified?
2. Which Java entity/repository or service owns writes and reads for that
   history? Member 5 must reuse the agreed owner rather than creating duplicate
   mappings or tables.
3. Authentication currently represents the session principal by email and
   grants server-side roles. If persistence requires `app_users.id`, what
   approved lookup maps that authenticated email to the correct user ID?
4. Confirm whether history needs dispute ID, previous status, new status,
   actor, timestamp, and any reason/comment. The draft's `status_history`
   contains no reason column, so reason storage cannot be assumed.
5. Should create actions be recorded in the same history stream, or is history
   limited to status changes?
6. How will the history write participate in the same transaction as the
   dispute update? Confirm the persistence technology, transaction manager, and
   rollback expectation.
7. What are the approved read-access, retention, and delete/retention rules for
   history records?

### Proposed contract — requires Member 2 confirmation

The isolated scaffold currently declares:

```java
void recordCreated(Dispute dispute, WorkflowActor actor);

void recordStatusChange(
        Dispute dispute,
        DisputeStatus previousStatus,
        DisputeStatus newStatus,
        WorkflowActor actor);
```

These are proposed Java integration boundaries only. They do not select a
table, assert that a history write succeeds, define a reason field, or establish
an actor-ID mapping. Runtime integration must wait for Member 2's confirmed
persistence contract. Status and history must be committed or rolled back
together if the approved storage supports a shared transaction; this has not
yet been verified.

## Team/mentor workflow approvals

The current enum contains `OPEN`, `UNDER_REVIEW`, `RESOLVED`, and `REJECTED`.
The code currently permits direct assignment of a requested enum status. No
approved transition policy is represented in the implementation.

The team/mentor must formally decide:

1. The complete set of statuses; confirm that no additional statuses are
   introduced.
2. The exact allowed transitions between statuses.
3. Which roles may perform each transition and whether assignment/ownership
   affects permission.
4. Whether same-status updates are rejected, accepted, or treated as no-ops.
5. Which statuses are terminal and what “closed” means for workflow and
   duplicate detection.
6. Whether reopening is permitted; if so, required supervisor approval,
   evidence/reason, actor attribution, and history requirements.
7. Whether rejection requires a reason, which reasons are permitted, and how
   that reason is stored.
8. Whether closure is a separate action/status or is represented by an
   existing status, and whether closure requires a reason.
9. Whether any other action (notes, evidence, merchant response) has a distinct
   role or approval policy.

No transition matrix, supervisor rule, reason requirement, or terminal-status
classification is decided by this document.

## Proposed integration interfaces

The following are proposals based on the isolated scaffolding. They do not
constitute Member 1/2 implementation contracts or approval to activate runtime
wiring.

```java
public interface TransactionEligibility {
    void validate(DisputeRequest request, WorkflowActor actor);
}

public interface DisputeTransitionPolicy {
    void validateTransition(
            DisputeStatus currentStatus,
            DisputeStatus requestedStatus,
            WorkflowActor actor);
}

public interface DisputeStatusHistory {
    void recordCreated(Dispute dispute, WorkflowActor actor);

    void recordStatusChange(
            Dispute dispute,
            DisputeStatus previousStatus,
            DisputeStatus newStatus,
            WorkflowActor actor);
}
```

`WorkflowActor` is derived from the existing server-side `Authentication`;
identity and roles must not come from request JSON. The existing session
authentication, authorization rules, and CSRF protections remain the security
boundary. The workflow service is not currently registered with the running
application.

## Blockers before runtime integration

- [ ] Member 1/2 confirms the transaction lookup owner and request/response or
  Java service contract.
- [ ] Member 1/2 confirms the transaction identifier and ownership/customer
  mapping.
- [ ] Member 1/2 confirms the official posting-date source; do not infer it
  from `occurred_at`.
- [ ] Team/mentor formally approves transaction eligibility criteria.
- [ ] Team/mentor approves duplicate identity, open-status set, resubmission
  behavior, and duplicate response; Member 2 approves any database-level
  protection.
- [ ] Member 2 confirms the deployed/approved history storage contract without
  adding a duplicate entity, repository, table, or migration.
- [ ] Member 2 confirms actor-ID resolution, required history attributes,
  reason storage (if applicable), atomicity, and retention behavior.
- [ ] Team/mentor approves the complete status set, transition matrix, role
  permissions, same-status behavior, terminal states, reopening approval, and
  rejection/closure reason requirements.
- [ ] The approved contracts can be wired without no-op adapters or
  success-shaped fallbacks, while preserving the existing routes, request and
  response formats, authentication, authorization, CSRF, and portal behavior.

Until these blockers are resolved, preserve the current create and status
endpoint behavior. Do not claim transaction eligibility or workflow history
was checked or recorded.
