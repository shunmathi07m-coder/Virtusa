# Upgrade Plan: Virtusa Dispute Management (20261214060023)

- **Generated**: 2026-12-14 11:31 +05:30
- **HEAD Branch**: N/A
- **HEAD Commit ID**: N/A

> Version control is unavailable because the workspace is not a Git repository; upgrade changes will remain uncommitted in the working directory.

## Available Tools

**JDKs**
- JDK 21: not available (baseline will be skipped)
- JDK 25.0.1: `C:\Program Files\Java\jdk-25\bin` (target JDK, available)

**Build Tools**
- Maven Wrapper 3.3.4 → Maven 3.10.2 (available in both Maven projects; wrapper will be used)
- System Maven: not available

## Guidelines

> Note: You can add any specific guidelines or constraints for the upgrade process here if needed, bullet points are preferred.

## Options

- Working branch: appmod/java-upgrade-20261214060023 (not created because version control is unavailable)
- Run tests before and after the upgrade: true

## Upgrade Goals

- Java runtime and compilation target: 25 (latest LTS)

## Technology Stack

| Technology/Dependency | Current | Min Compatible Version | Why Incompatible |
| --------------------- | ------- | ---------------------- | ---------------- |
| Java, root Maven app (`pom.xml`) | 21 | 25 | User requested Java 25 LTS |
| Java, backend Maven app (`backend/pom.xml`) | 21 | 25 | User requested Java 25 LTS |
| Spring Boot, root Maven app | 4.2.0 | 4.2.0 | No framework change requested; retain existing version |
| Spring Boot, backend Maven app | 4.2.0 | 4.2.0 | No framework change requested; retain existing version |
| Maven Wrapper, root app | 3.3.4 / Maven 3.10.2 | Existing | Wrapper version supports the target build setup |
| Maven Wrapper, backend app | 3.3.4 / Maven 3.10.2 | Existing | Wrapper version supports the target build setup |
| maven-compiler-plugin, root app | Spring Boot parent-managed | Spring Boot parent-managed | No explicit incompatible version pin found |
| spring-boot-maven-plugin, both apps | Spring Boot parent-managed | Spring Boot parent-managed | Managed by existing Spring Boot parent |

## Derived Upgrades

- Update Java-version requirements in the active backend setup documentation to Java 25, matching the new build target.
- Keep both Maven wrapper distributions and Spring Boot versions unchanged; no incompatible build tool or framework version was found.

## Impact Analysis

### Dependency Changes

| File | Dependency | Current | Action | Target | Reason |
|------|-----------|---------|--------|--------|--------|
| `pom.xml` | `java.version` | 21 | upgrade | 25 | User-requested Java LTS target |
| `backend/pom.xml` | `java.version` | 21 | upgrade | 25 | User-requested Java LTS target |

### Source Code Changes

No source compatibility patterns requiring changes were found. Static search found no use of JDK-internal packages or reflective access patterns that need remediation for Java 25.

### Configuration Changes

No application configuration changes are required for a Java target-only upgrade.

### CI/CD Changes

No CI/CD files or pinned Java runtime/container settings were found in the project.

### Documentation Changes

| File | Location | Current | Required Change | Reason |
|------|----------|---------|----------------|--------|
| `backend/README.md` | Requirements | Java 21 or later | State Java 25 or later | Make the minimum supported backend JDK explicit |
| `backend/docs/BACKEND_SETUP.md` | Requirements | Java 21 | State Java 25 | Align setup prerequisites with the upgraded project target |
| `backend/docs/BACKEND_SETUP.md` | Neon preflight runner requirements | Java 21 JDK | State Java 25 JDK | The runner uses `java`/`javac` and must match the supported setup |

Historical diagnostic and handover reports that describe prior Java 21 builds are not changed.

### Risks & Warnings

- **Runtime behavior is not database-backed verified**: the backend startup requires approved database credentials and schema preflight; this upgrade will not start the service or access a database. **Mitigation**: compile all production and test sources and run the complete test suites under JDK 25; perform approved database/runtime validation separately.
- **Java 21 baseline unavailable**: only JDK 25.0.1 is installed, so pre-upgrade compilation/test baseline cannot be measured. **Mitigation**: treat the baseline step as skipped and require all available test suites to pass under the target JDK.

## Upgrade Steps

- Step 1: Setup Environment
  - **Rationale**: Confirm the requested target JDK and project wrappers are available before running builds.
  - **Changes to Make**: None; JDK 25.0.1 is installed and each Maven app has a Maven 3.10.2 wrapper.
  - **Verification**: Confirm Java/Javac 25 and wrapper availability; expected result is all target tools available.
- Step 2: Setup Baseline
  - **Rationale**: Measure pre-upgrade behavior when the project's current JDK is available.
  - **Changes to Make**: None.
  - **Verification**: Skipped because JDK 21 is not installed; no baseline build or tests can run with the project's current JDK.
- Step 3: Upgrade Java Target and Runtime Documentation
  - **Rationale**: Change both independent Maven apps to Java 25 LTS and keep active backend setup guidance consistent.
  - **Changes to Make**: Apply all Dependency Changes and Documentation Changes in Impact Analysis.
  - **Verification**: From each Maven project root, run `.\mvnw.cmd clean test-compile -q` using JDK 25; expected result is successful compilation of production and test sources.
- Step 4: Final Validation
  - **Rationale**: Verify the final Java targets and require all tests to pass on the target JDK.
  - **Changes to Make**: Resolve any Java 25 build or test failures without unrelated changes.
  - **Verification**: In each Maven project, run `.\mvnw.cmd clean test-compile -q` and `.\mvnw.cmd clean test -q` with JDK 25; expected result is compilation success and 100% tests passing.

- CVE Validation & Fix: Inspect resolved direct dependencies in both Maven apps and scan dependencies with known versions. Fix reported, applicable vulnerabilities, verify compilation, and re-scan.
