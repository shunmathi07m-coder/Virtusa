# Member 5 Test Readiness

## Purpose and boundaries

This document inventories existing backend test coverage and prepares future
Member 5 workflow tests without implementing or activating workflow behavior.
It does not approve any status, role, eligibility, duplicate, SLA, or
provisional-credit rule. Draft migrations are not treated as deployed schema.

The Stage 9A baseline is **63 tests passed, 0 failed, 0 errors, 0 skipped**.
The backend command was `.\mvnw.cmd test`, run from the `backend` directory.
The build succeeded with exit code 0. Maven emitted two HTTP 401 dependency
feed metadata warnings; they did not prevent the test run.

Status meanings used here:

- **READY** — can be tested now using current behavior or rule-free contracts.
- **PARTIALLY READY** — some technical behavior is testable, but a portion
  awaits a contract or approval.
- **BLOCKED — MEMBER 1** — requires transaction lookup or ownership contract.
- **BLOCKED — MEMBER 2** — requires approved persistence/schema/history
  contract.
- **BLOCKED — APPROVAL** — requires a mentor/team decision before expected
  behavior can be asserted.

## Existing test coverage inventory

The method descriptions below reflect what the test code asserts. The counts
per class are the Stage 9A Surefire results; the controller parameterized test
expands into multiple test executions.

| Test class | Executed tests | Existing methods and what they verify |
|---|---:|---|
| `DisputeServiceTest` | 15 | `createDisputeSavesNewDispute` saves a dispute, sets initial `OPEN`, uses the linked customer's name and relationship. `createDisputeRejectsExistingReferenceBeforeSaving` rejects an existing reference before persistence. `createDisputeTranslatesDatabaseUniqueViolation` maps a PostgreSQL unique-violation SQL state to the existing duplicate-reference exception. `createDisputeRethrowsNonUniqueDatabaseConstraintViolation` propagates a different constraint violation. `createDisputeRejectsAnAccountWithoutLinkedCustomer` rejects an account without a customer profile and does not save. `updateStatusChangesAndSavesDispute` saves a requested enum status. `updateStatusThrowsWhenDisputeIsMissing` reports a missing dispute and does not save. `getAllDisputesReturnsRepositoryResults` returns repository results. `getsOnlyDisputesBelongingToCustomer` uses customer-scoped lookup. `getDisputeByIdReturnsExistingDispute` returns a found dispute. `getDisputeByIdThrowsWhenMissing` reports a missing dispute. `deleteDisputeDeletesExistingDispute` deletes a found dispute. `deleteDisputeThrowsWhenMissing` does not delete a missing dispute. `findByReferenceNoReturnsExistingDispute` returns a found reference. `findByReferenceNoThrowsWhenMissing` reports a missing reference. |
| `DisputeControllerTest` | 29 | `createsDispute` verifies the create route returns 201 and a reference field. `retrievesAllDisputes` uses the customer-scoped service path. `allowsStaffToListAllDisputes` uses the staff list path. `retrievesDisputeById` uses customer-scoped lookup. `returnsNotFoundForMissingDisputeId` asserts the 404 ProblemDetail response. `updatesStatusUsingPut` delegates the PUT status request. `returnsNotFoundWhenUpdatingMissingDispute` asserts not-found mapping on PUT. `preservesStatusUpdateUsingPatch` delegates PATCH status. `searchesByReferenceNumberPath` verifies path lookup. `returnsNotFoundWhenReferenceNumberDoesNotExist` asserts not-found response. `preservesReferenceNumberQuerySearch` verifies query lookup. `deletesDispute` asserts 204 and service delegation. `returnsNotFoundWhenDeletingMissingDispute` asserts delete not-found response. `returnsConflictForDuplicateReferenceWithoutDatabaseDetails` asserts 409 ProblemDetail and hides database details. `rejectsInvalidCreateRequest` is parameterized across invalid create inputs and checks 400 validation errors without service interaction. `rejectsMissingRequiredCreateFields` checks required create fields. `rejectsInvalidStatus` checks unsupported status JSON produces a safe 400 response. `rejectsNullStatus` checks null status validation. `rejectsMalformedJsonWithoutExposingParserDetails` checks safe malformed-JSON response. `returnsProblemDetailForMissingSearchQueryParameter` checks the required query parameter error. `rejectsInvalidPathId` checks invalid path type response. |
| `DisputeSecurityTest` | 7 | `requiresAuthenticationToReadDisputes` rejects anonymous dispute reads. `allowsCorsPreflightForDisputeCreation` verifies configured CORS preflight headers. `customerReadsOnlyTheirDisputes` routes customer read to customer-scoped service. `customerCannotUpdateDisputeStatus` denies customer status update. `analystCanReadAndUpdateDisputes` permits analyst read and status update with CSRF. `authenticatedUnknownRoleCannotReadDisputes` denies an unrecognized role. `customerWriteRequiresCsrfAndAuthenticatedCustomerRole` rejects create without CSRF, then submits a request containing an untrusted `customerName` with CSRF and verifies the authenticated email reaches the service and the request value is bound. The service-level test separately verifies the profile name and customer relationship are authoritative. |
| `AuthServiceTest` | 5 | `registersCustomerWithBcryptHashAndCustomerRecord` verifies normalized account data, BCrypt storage, and customer creation. `rejectsDuplicateEmailWithoutWriting` rejects duplicate email without persistence writes. `authenticatesCorrectDatabasePassword` verifies valid password and role result. `rejectsIncorrectDatabasePasswordWithGenericError` asserts generic unauthorized credentials behavior and avoids customer lookup. `rejectsPasswordExceedingBcryptByteLimitAsInvalidCredentials` maps an over-limit password to the same generic unauthorized behavior. |
| `AuthControllerTest` | 4 | `registersCustomer` checks registration status and selected response fields. `rejectsInvalidEmailAndWeakPassword` checks request validation. `rejectsInvalidLoginEmail` checks login validation. `createsServerSessionOnLogin` checks successful login response, no access token field, and security-context persistence. |
| `WorkflowActorTest` | 3 | `capturesEmailAndAuthoritiesFromAuthenticatedPrincipal` checks extraction of authenticated email/authorities. `rejectsUnauthenticatedPrincipal` rejects an unauthenticated principal. `makesAuthoritiesImmutable` checks the authority set cannot be mutated. |
| **Total** | **63** | Counts match the recorded Stage 9A baseline. |

### Existing behavior versus remaining regression gaps

Existing create, status PUT/PATCH, selected JSON/error behavior,
customer/staff role paths, CSRF for create and analyst PUT, and basic login
session-context creation already have coverage. New tests should not repeat
those same assertions without extending them to a changed integration boundary.

Genuine gaps relevant to preserving behavior:

- A full login/session-cookie/protected-request/logout round trip is not shown
  by the listed tests; current coverage tests session-context save and
  authenticated requests separately.
- Admin-only delete permission is not explicitly asserted in
  `DisputeSecurityTest`.
- Missing-CSRF rejection for status PATCH and DELETE is not explicitly shown
  in the existing security tests.
- Status controller methods currently do not pass `Authentication` to the
  service. Actor forwarding is therefore a future integration test, not
  existing coverage.
- No test currently exercises the inactive `DisputeWorkflowService` orchestration.
- No test proves transaction lookup, transaction-owner validation,
  duplicate-open protection, persisted history/audit, or status/history
  rollback.
- The legacy migration and live schema state are not proven by this unit and
  MockMvc suite.

## Tests safe to add now

These tests do not require new business rules or Member 1/2 integrations:

| Scenario | Status | Suggested location | Expected scope |
|---|---|---|---|
| `WorkflowActor.from(null)` rejects null authentication | READY | Existing `WorkflowActorTest` | Assert the current guard fails explicitly. Do not add a new actor-source convention. |
| `WorkflowActor` rejects blank email and defensively copies authorities | READY | Existing `WorkflowActorTest` | Assert existing constructor invariants only. |
| Admin-only delete route authorization | READY | Existing `DisputeSecurityTest` | Verify admin is permitted and customer/analyst are denied according to current `SecurityConfig`; include CSRF for a state-changing request. |
| CSRF checks for current PATCH and DELETE routes | READY | Existing `DisputeSecurityTest` | Verify missing CSRF is rejected and valid CSRF reaches the existing service authorization path. Do not change the path rules. |
| Full cookie-backed session flow | PARTIALLY READY | New security integration test only if test configuration supports auth services | Exercise login, retain session cookie/context, call a protected route, then logout. Reuse existing auth implementation and isolated test setup; do not contact Neon or assume production data. |
| Assert existing create/status response contract fields more completely | PARTIALLY READY | Existing `DisputeControllerTest` | Add only assertions for documented fields not already covered; compare against `API_DOCUMENTATION.md`/OpenAPI and do not alter response shape. |

Do not introduce a test asserting that the inactive workflow service is
automatically wired. Its deliberate lack of Spring registration is a current
safety boundary.

## Blocked future workflow scenarios

| Scenario | Status | Why blocked / required contract |
|---|---|---|
| Transaction found/missing, lookup errors, and available fields | BLOCKED — MEMBER 1 | No transaction entity/service/API exists in backend Java; need the real lookup signature and outcomes. |
| Transaction ownership match/mismatch | BLOCKED — MEMBER 1 | Need authoritative transaction owner and mapping to the authenticated customer plus mismatch behavior. |
| 120-day posting-date boundary | BLOCKED — MEMBER 1 | Need authoritative posting-date source. Exact boundary inclusivity, date/time-zone and clock semantics require approval; do not use draft `occurred_at` by assumption. |
| Dispute reference-number generation | PARTIALLY READY | Current create request requires `referenceNo` and backend passes it through; owner/generation contract for the wider system is unknown. Test any changed behavior only after coordination and API approval. |
| Persisted status history, actor ID, fields and audit | BLOCKED — MEMBER 2 | History and audit are not mapped/written in Java; require verified deployed storage, owner contract, fields, and actor email-to-ID behavior. |
| Atomic rollback when history/audit write fails | BLOCKED — MEMBER 2 | No persisted writer exists to test. Requires approved storage and proof both writes use the intended transaction manager. |
| Duplicate-open database enforcement/concurrency | BLOCKED — MEMBER 2 | No duplicate-open query/constraint is implemented; requires approved semantics and a verified persistence design. Do not treat migrations as deployed. |
| Valid/invalid transitions, same-status updates, closed-case read-only behavior | BLOCKED — APPROVAL | Requires formal status matrix and definitions for same-status, terminal and closed states. |
| Supervisor-authorized reopening and role matrix | BLOCKED — APPROVAL | Requires approved reopening process, supervisor role/permission, evidence/reason rules and history requirements. |
| Duplicate identity, open states, repeat submissions and response | BLOCKED — APPROVAL | No duplicate-open rule is approved; define matching key, status set, resubmission and API behavior before writing expected assertions. |
| Eligibility interpretation beyond technical lookup | BLOCKED — APPROVAL | Eligibility policy and any 120-day rule interpretation must be formally approved. |
| Rejection/closure reason requirements | BLOCKED — APPROVAL | Current status request accepts only status; requirements and storage/API behavior are undecided. |
| SLA warning at two days or less | BLOCKED — APPROVAL | Supplied problem summary states a threshold, but clock start, calendar, pause rules, warning output/owner and persistence are unspecified. |
| Provisional-credit request within one business day | BLOCKED — APPROVAL | Requires definition of eligibility, trigger, business calendar, deadline semantics and transaction integration. |
| Provisional-credit reversal | BLOCKED — APPROVAL | Trigger, timing, actor, state effect and persistence are not specified. |
| Workflow exception HTTP mappings | BLOCKED — APPROVAL | Need approved public status codes/messages. Preserve existing `ProblemDetail` conventions and mappings. |

## Test organization and dependencies

### Unit tests

- Extend `WorkflowActorTest` for rule-free actor construction invariants.
- After approval and implementation, add focused transition-policy tests and
  workflow-service orchestration tests. Mock external collaborators for
  delegation, actor forwarding, typed failures, and short-circuit behavior.
- Unit mocks cannot establish database persistence, isolation, uniqueness
  under concurrency, or transaction rollback.

### MockMvc and security tests

- Keep `DisputeControllerTest` for routes, request/response compatibility,
  validation and ProblemDetail behavior.
- Keep `DisputeSecurityTest` as the filter-chain-level route, role, session
  principal and CSRF test location.
- For workflow actor forwarding, create authenticated principals in the
  security test and verify service receives identity derived from that
  principal; never send actor identity or roles in request JSON.
- Any newly approved workflow authorization must add to, not replace or weaken,
  existing Spring Security route authorization.

### Database integration tests

- Add only after Member 2 confirms the existing persistence owner, deployed
  schema contract and transaction behavior.
- Use an isolated, disposable PostgreSQL instance/database and test-owned
  data. Never use Neon or shared environments. Current Maven dependencies do
  not include Testcontainers; adding dependencies is outside this document and
  requires separate approval.
- Verify status/history atomicity by forcing a real history-write failure and
  reading back both records. A mocked history writer is insufficient.
- Verify duplicate/concurrency guarantees only after the rule and persistence
  mechanism are approved.
- Do not add or execute migrations as a testing shortcut. Draft V1–V4 are not
  proof of deployed schema.

## Test data and external dependencies

- Use synthetic identifiers such as `customer@example.test`,
  `TX-test-*`, and unique reference values; never copy real customer or
  transaction data.
- For unit/MockMvc tests, mock service boundaries as existing tests do and
  construct principals with synthetic identities and authorities.
- For full auth integration, create isolated test users and clean up or roll
  back all database state.
- For database integration, use a test-owned PostgreSQL instance, explicit
  fixtures, and cleanup/transaction rollback. Do not depend on pre-existing
  database records.
- Transaction lookup should be a mock/stub at the workflow unit-test boundary;
  separately test any confirmed adapter against its real contract or a
  controlled test service. Do not call a live external service.

## Regression checklist

- [ ] Customer portal create/list/detail/reference routes, request fields and
  response shapes remain compatible.
- [ ] Analyst list/read and both status PUT/PATCH routes keep their existing
  behavior unless separately approved.
- [ ] The customer name/owner continues to come from the authenticated account,
  not untrusted request identity fields.
- [ ] Session authentication remains server-side; workflow actor identity is
  derived from `Authentication`, never request JSON.
- [ ] Existing route-level customer, analyst and admin authorization remains
  enforced.
- [ ] CSRF remains required for state-changing requests, including any
  unchanged or modified workflow route.
- [ ] Existing ProblemDetail response behavior remains stable; new mappings
  are added only after the public error contract is approved.
- [ ] Existing database records are not rewritten, deleted, or interpreted
  using unverified draft migrations. Integration tests use isolated data.
- [ ] Full backend suite completes with exit code 0 and no new failures against
  the Stage 9A baseline.

## Baseline and comparison procedure

Run from the backend directory:

```powershell
.\mvnw.cmd test
```

Recorded Stage 9A result: **63 passed, 0 failed, 0 errors, 0 skipped; build
success, exit code 0**. Maven reported two HTTP 401 dependency-feed metadata
warnings, which did not prevent test execution.

After future approved test additions, report both the new test counts and the
full-suite totals. Compare failure/error counts to zero and explain any
unexpected skipped tests. A passing count alone is insufficient if the command
exits non-zero. Preserve the baseline as a reference; the suite may grow as
approved integration coverage is added.

## Readiness summary

- **READY:** rule-free `WorkflowActor` invariant coverage and missing current
  security regression checks (admin delete and PATCH/DELETE CSRF), subject to
  keeping their assertions aligned with existing security configuration.
- **PARTIALLY READY:** cookie-backed full session test and fuller documented
  response assertions; require isolated application test setup or careful
  comparison with the API contract.
- **BLOCKED — MEMBER 1:** transaction lookup, transaction ownership, posting
  date, missing-transaction behavior, eligibility adapter and transaction
  reference coordination.
- **BLOCKED — MEMBER 2:** deployed history/audit persistence, actor ID mapping,
  atomic status/history rollback and duplicate persistence protection.
- **BLOCKED — APPROVAL:** transition, duplicate, eligibility interpretation,
  role, rejection/closure/reopening, SLA and provisional-credit expected
  behavior.

No unapproved workflow rule is ready to be asserted, and workflow scaffolding
must remain inactive until its technical dependencies and required approvals
are confirmed.

## Stage 21 — Customer Creation Regression Validation

### Stage 19–20 coverage review

- `DisputeController.createDispute` passes the deserialized request and
  `authentication.getName()` to `DisputeService`.
- `DisputeService.createDisputeSavesNewDispute` supplies `"Untrusted name"`
  in the request, then asserts the created dispute uses `"Verified Customer"`
  from the linked profile and retains the exact `Customer` relationship.
- `DisputeSecurityTest.customerWriteRequiresCsrfAndAuthenticatedCustomerRole`
  now submits a deliberately different client `customerName` under the
  authenticated customer principal, verifies CSRF remains required, and
  captures that the request value is bound while the authenticated email is
  passed to the service.
- Existing validation coverage remains in
  `DisputeControllerTest.rejectsInvalidCreateRequest` and
  `rejectsMissingRequiredCreateFields`. Existing duplicate-reference coverage
  remains in service pre-check/database-unique-violation tests and
  `DisputeControllerTest.returnsConflictForDuplicateReferenceWithoutDatabaseDetails`.
- No duplicate service/name/ownership test was added. The security regression
  was strengthened in the existing test method to cover the authenticated
  request boundary alongside the existing service assertions.

### Actual full-suite result

Command run from the backend directory on 2026-12-14:

```powershell
.\mvnw.cmd test
```

- **Tests:** 67 total; 67 passed; 0 failed; 0 errors; 0 skipped.
- **Build:** `BUILD SUCCESS`; process exit code 0.
- **Warnings:** Maven could not fetch metadata from the Flyway Community and
  Redgate Maven feeds (HTTP 401). The JVM also emitted Byte Buddy dynamic-agent
  loading warnings. They did not prevent compilation or test execution.
- **Baseline comparison:** Stage 11 recorded 67 passing tests. This run also
  has 67 passing tests and no failures/errors/skips; no test cases were added,
  only an existing security test assertion was strengthened. The 67-test
  baseline remains unchanged.
- **Files changed in Stages 19–21:** this test-readiness document and
  `src/test/java/com/virtusa/dispute/security/DisputeSecurityTest.java`.
- **Runtime behavior:** no production Java code, API, authentication,
  authorization, CSRF, schema, migration, dependency, or frontend files were
  changed.

### Remaining gaps and boundaries

The test demonstrates controller binding and authenticated-email forwarding;
the separate service unit test demonstrates that persisted dispute identity
comes from the linked customer profile. There is no single full database-backed
create flow in this suite, and no such test was introduced because the current
test setup mocks the service at the security boundary and does not provide an
isolated persistence integration environment. Transaction eligibility,
duplicate-open behavior, history/audit persistence and workflow transitions
remain untested pending Member 1/2 contracts and required mentor/team approvals.
Workflow scaffolding remains inactive and functional workflow implementation
remains blocked.

## Stages 22–24 — Existing API Regression Review and Validation

### Stage 22 — Coverage review

Coverage was compared with [API_DOCUMENTATION.md](API_DOCUMENTATION.md),
[DisputeController.java](../src/main/java/com/virtusa/dispute/controller/DisputeController.java),
[DisputeService.java](../src/main/java/com/virtusa/dispute/service/DisputeService.java),
and [GlobalExceptionHandler.java](../src/main/java/com/virtusa/dispute/exception/GlobalExceptionHandler.java).
The API documentation describes PUT and PATCH status updates as having the
same request and response behavior.

| Endpoint | Existing coverage before Stage 23 | Finding |
|---|---|---|
| Create dispute | 201 response, validation/malformed JSON, duplicate reference 409; security test covers CUSTOMER role and CSRF. | Existing coverage was adequate; no new create test. |
| Retrieve by ID | Success, missing ID 404, invalid path ID; customer-scoped service path and staff listing covered. | Core behavior already covered. The missing-ID test was strengthened to assert ProblemDetail title/status. |
| Retrieve by reference | Path success and 404; query success and missing query parameter 400. | Query lookup's 404 path was not directly exercised; a focused route-specific 404 test was added. |
| List disputes | Customer-scoped and staff success with results; unauthorized role denied. | Empty-list serialization (`[]`) is not directly asserted. No test added because current successful list coverage exercises the endpoint and no behavior change is in scope. |
| Update status (PUT) | Success, missing-dispute 404, invalid enum 400, null status coverage through PATCH; analyst permission with CSRF. | Added ProblemDetail status/title checks to existing PUT errors and explicit missing-CSRF/anonymous security assertions for PUT. |
| Update status (PATCH) | Success, null status 400, valid CSRF and missing-CSRF denial. | Missing-dispute 404 and unknown-enum 400 parity with PUT were not directly asserted; focused parity tests were added. |
| Delete dispute | 204, missing-dispute 404, admin allowed/customer and analyst denied, CSRF required. | Existing coverage was adequate. |

Across relevant errors, tests now assert `application/problem+json`, HTTP
status, title, detail, validation errors where applicable, and sanitized
duplicate-reference output. `type` is documented as `about:blank`, but the
current standalone MockMvc test setup omits that property when serializing
these `ProblemDetail` instances. The new tests do not assert `type`; changing
the application or test serialization configuration is outside this scope.
Full application-context serialization of that optional field remains a test
setup gap.

### Stage 23 — Test improvements

Only test files were changed:

- [DisputeControllerTest.java](../src/test/java/com/virtusa/dispute/controller/DisputeControllerTest.java):
  added query-reference 404 and PATCH missing-dispute/invalid-status parity
  cases; strengthened core ProblemDetail assertions for existing ID 404,
  duplicate-reference 409, and PUT invalid-status 400 coverage.
- [DisputeSecurityTest.java](../src/test/java/com/virtusa/dispute/security/DisputeSecurityTest.java):
  added denial of anonymous status updates; extended existing CSRF coverage to
  PUT as well as PATCH/delete.

No existing test was duplicated or removed. Across all six test classes, the
latest suite contains 71 test executions (controller: 32, security: 10).
Historical Stage 9A and Stage 11 count entries above remain unchanged as
historical records.

### Stage 24 — Full backend validation

Command run from the backend directory on 2026-12-14:

```powershell
.\mvnw.cmd test
```

- **Tests:** 71 total; 71 passed; 0 failed; 0 errors; 0 skipped.
- **Build:** `BUILD SUCCESS`; exit code 0.
- **Baseline comparison:** Stage 11 baseline was 67 passed. The current suite
  is four test executions larger and has no failures, errors, or skips.
- **Warnings:** Maven could not fetch metadata from the Flyway Community and
  Redgate Maven feeds (HTTP 401). The JVM also emitted Byte Buddy dynamic
  agent-loading warnings. Compilation and tests completed successfully; these
  warnings did not affect the result.
- **Iteration note:** The first test run with strict `ProblemDetail.type`
  assertions failed five assertions because standalone MockMvc did not emit
  that property. Assertions were narrowed to fields present in the existing
  test setup; the final full-suite run passed. No production workaround was
  made.

### Stage 22–24 outcome and remaining gaps

- Successful/not-found/validation/conflict behavior for existing routes is
  covered as itemized above. PUT/PATCH status route behavior has explicit
  parity coverage for invalid status and missing disputes.
- The list endpoint's empty-array response is not explicitly tested.
- `ProblemDetail.type` serialization is not asserted in the current standalone
  test setup; application-context serialization would be needed to validate
  the documented field without changing production configuration.
- A persistent database-backed API lifecycle is not exercised by these
  controller/security tests.
- Changed files for Stages 22–24: only
  `src/test/java/com/virtusa/dispute/controller/DisputeControllerTest.java`,
  `src/test/java/com/virtusa/dispute/security/DisputeSecurityTest.java`, and
  this test-readiness document.
- Production Java code, API contracts, authentication, authorization, CSRF,
  database schema, migrations, dependencies, and frontend code were not
  changed. Runtime behavior is unchanged.
- Workflow scaffolding remains inactive; workflow implementation remains
  blocked pending Member 1/2 contracts and mentor/team approvals.

## Stages 25–27 — Authentication and Session Regression Tests

### Stage 25 — Coverage review

The authentication test layers were classified as follows:

| Test class | Test layer | Existing coverage and boundary |
|---|---|---|
| `AuthServiceTest` | Unit | Uses mocked repositories and a real password encoder. Covers valid login and generic rejection of incorrect or over-limit passwords. |
| `AuthControllerTest` | Standalone MVC | Uses mocked `AuthService` and `SecurityContextRepository`; covers registration, validation, successful login response, and context save. It does not run the security filters or prove session persistence. |
| `DisputeSecurityTest` | Spring Security filter-chain / MockMvc | Uses `SecurityConfig` and the real filter chain, but mocks application services. Before Stage 26 it covered dispute-route authentication, roles, and CSRF; it did not cover auth session retrieval, logout, or the CSRF-token endpoint. |

The existing service test already rejects invalid credentials. A controller
response assertion for the unauthorized ProblemDetail was missing. The
session endpoint, logout invalidation, auth-route CSRF, and actual CSRF-token
retrieval also lacked direct tests. Login-to-logout behavior could be tested
at the filter-chain/servlet-session level, but this MockMvc setup does not
perform a real browser or network cookie round trip.

### Stage 26 — Safe test improvements

Only test files were changed:

- `src/test/java/com/virtusa/dispute/auth/AuthControllerTest.java`:
  added `rejectsInvalidLoginCredentialsWithUnauthorizedProblemDetail`, which
  verifies HTTP 401, the current ProblemDetail media type/detail, and that
  failed login does not save a security context.
- `src/test/java/com/virtusa/dispute/security/DisputeSecurityTest.java`:
  added `sessionLoginAuthorizationAndLogoutUseTheSecurityFilterChain`. It
  verifies anonymous session/logout denial, CSRF-token retrieval, login
  rejection without CSRF, successful login with CSRF, authenticated session
  retrieval, a customer-authorized dispute read, customer denial for a
  status update, logout rejection without CSRF, successful CSRF-protected
  logout, servlet-session invalidation, and denial of a subsequent anonymous
  session request.

This is a MockMvc test of the configured Spring Security filter chain and
servlet session using mocked `AuthService`/`DisputeService`; it is not a
database-backed or real-cookie/browser integration test. The test validates
the current behavior only and introduces no workflow rule.

### Stage 27 — Full backend validation

Command run from the backend directory on 2026-12-14:

```powershell
.\mvnw.cmd test
```

- **Tests:** 73 total; 73 passed; 0 failed; 0 errors; 0 skipped.
- **Build:** `BUILD SUCCESS`; process exit code 0.
- **Baseline comparison:** Stage 24 recorded 71 passing tests; this run has
  two additional test executions, both passing.
- **Warnings:** Maven could not fetch metadata from the Flyway Community and
  Redgate Maven feeds (HTTP 401). The JVM also emitted Byte Buddy dynamic
  agent-loading warnings. Compilation and all tests succeeded; these
  warnings did not affect the result.

### Stages 25–27 outcome and remaining gaps

- Invalid credential behavior is covered in the service unit test and the
  controller's unauthorized response mapping.
- Auth route access, CSRF-token retrieval/enforcement, logged-in session
  retrieval, customer role restrictions, logout response, and servlet-session
  invalidation now have filter-chain-backed MockMvc coverage.
- A real `JSESSIONID` cookie round trip through a running server/browser,
  database-backed login/logout, session expiry, and multi-session behavior
  remain untested; the current suite does not establish those behaviors.
- Changed files for Stages 25–27: only
  `src/test/java/com/virtusa/dispute/auth/AuthControllerTest.java`,
  `src/test/java/com/virtusa/dispute/security/DisputeSecurityTest.java`, and
  this test-readiness document.
- Production Java code, security configuration, API contracts, schema,
  migrations, dependencies, and frontend code were not changed. Runtime
  behavior is unchanged.
- Workflow scaffolding remains inactive. Workflow implementation remains
  blocked pending Member 1/2 contracts and mentor/team approvals.
