# Implementation Plan - DEMO-101

## Status

**Implementation, code-review remediation, and formal verification complete; Step 8 complete, PR #2 created**

This plan is generated from `architecture.md`, `requirements.md`, and `design-review.md`. The user authorized application implementation on 2026-12-31 and clarified that a Maven application project is not required. Maven build scaffolding remains removed.

The requirements and architecture baselines are approved. TASK-01 Maven setup is not required. TASK-02 through TASK-13 are implemented. Step 6 findings CR-01 through CR-04 have implementation dispositions. Step 7 verification is complete: production and test sources compile with `javac --release 21`; 43 of 46 focused TestNG tests passed, with 0 failures and 3 symlink tests skipped because this Windows environment cannot create symlinks. Live `apache/commons-lang` API, clone, report generation, and cleanup completed with exit 0. Exact-version advisory queries returned 0 advisories for the three local test dependencies. The Windows cleanup fix is implemented and tested. PR #1 was closed and not merged after explicit approval. PR #2 was recreated through the current Copilot Agent Mode session using `gh CLI`; exact GitHub Copilot Agent Mode UI creation is not demonstrated. PR #2 is open and not merged.

## Execution Principles

- Execute tasks in dependency order.
- Complete and verify one task before starting dependent tasks.
- Follow the approved URL, README, Maven-metadata extraction, report, error, timeout, and redaction behavior.
- Preserve `DEMO-101`, FR, NFR, and AC traceability in implementation and tests.
- Mark unavailable environment values or tools as `Not Found`.

## Decision Register

| Decision ID | Required Decision | Blocking Tasks |
|---|---|---|
| DEC-01 | Resolved 2026-12-30: Java 21 LTS; Maven application project is not required per user clarification on 2026-12-31 | None |
| DEC-02 | Resolved 2026-12-30: use unauthenticated REST API for repository name/description and clone public repositories for README/Maven files | None |
| DEC-03 | Resolved 2026-12-30: accept only canonical HTTPS URLs in the form `https://github.com/{owner}/{repo}` | None |
| DEC-04 | Resolved 2026-12-30: root-level README only; prefer `README.md`, then `README`, `README.adoc`, and `README.rst`, case-insensitively | None |
| DEC-05 | Resolved 2026-12-30: inspect root and module `pom.xml` files, including `dependencyManagement`; report `groupId`, `artifactId`, `version`, and `scope` | None |
| DEC-06 | Resolved 2026-12-30: stdout report with Repository Name, Description, README, and Maven Dependencies sections; missing supported fields use `Not Found` | None |
| DEC-07 | Resolved 2026-12-30: invalid or inaccessible repository, clone, network, API, and output failures return a sanitized error and non-zero CLI status; no report is emitted | None |
| DEC-08 | Resolved 2026-12-30: redact common credentials before rendering/logging; document detection limits | None |
| DEC-09 | Resolved 2026-12-30: after a successful clone, report valid fields and use `Not Found` for missing or unparseable README/Maven fields | None |
| DEC-10 | Resolved 2026-12-30: 120-second timeout per clone attempt; up to two transient retries with bounded backoff; honor remote retry guidance | None |
| DEC-11 | Resolved 2026-12-30: TestNG; Maven application project is not required | None |
| DEC-12 | Resolved 2026-12-30: 120-second timeout per API request; up to two transient network/429/5xx retries with bounded backoff; honor `Retry-After` within retry budget | None |
| DEC-13 | Resolved 2026-12-30: no separate performance target | None |

## Priority and Dependency Order

| Priority | Task ID | Task | Output | Dependencies | Status |
|---|---|---|---|---|---|
| P0 | TASK-00 | Approve architecture and resolve decisions | Approved requirements and architecture decisions | Human approval | Done |
| P0 | TASK-01 | Initialize project structure and test tooling | No Maven application project | TASK-00 | Not Required |
| P0 | TASK-02 | Implement public GitHub URL validation | Input validator and focused tests | Human approval | Implemented; test setup removed |
| P0 | TASK-03 | Define and implement typed application result and error types | Result model, absence reasons, safe error types | TASK-02 | Implemented |
| P0 | TASK-04 | Implement GitHub repository client adapter | REST API metadata and cloned files with bounded access behavior | TASK-03 | Implemented |
| P1 | TASK-05 | Implement repository metadata extraction | Name and description extraction with `Not Found` behavior | TASK-03, TASK-04 | Implemented |
| P1 | TASK-06 | Implement README extraction | Approved root README content or absence result | TASK-03, TASK-04 | Implemented |
| P1 | TASK-07 | Implement Maven dependency extraction | `groupId`, `artifactId`, `version`, and `scope` from root and module POMs | TASK-03, TASK-04 | Implemented |
| P1 | TASK-08 | Implement secret and sensitive-data filtering | Sanitized content and report/log safeguards | TASK-03 | Implemented |
| P1 | TASK-09 | Implement Markdown report renderer | Approved Markdown report output | TASK-03, TASK-05, TASK-06, TASK-07, TASK-08 | Implemented |
| P1 | TASK-10 | Implement orchestration and error handling | End-to-end success and graceful failure flow | TASK-02 to TASK-09 | Implemented |
| P1 | TASK-11 | Implement partial-result and `Not Found` policy | Deterministic missing-field behavior | TASK-03, TASK-05 to TASK-09 | Implemented |
| P1 | TASK-12 | Add unit tests | Coverage for validation, extractors, filtering, and rendering | TASK-02 to TASK-11 | Implemented |
| P1 | TASK-13 | Add integration and output-document tests | Public GitHub fixtures, Markdown output, and errors | TASK-04 to TASK-12 | Implemented with controlled adapters and fixtures |
| P1 | TASK-14 | Run verification suite and document evidence | Build, tests, secret scan, and verification report | TASK-12, TASK-13 | Done; see `verification-report.md` |
| P2 | TASK-15 | Perform structured code review | `review-findings.md` and unresolved finding disposition | TASK-14 | Done; CR-01 through CR-04 dispositioned |
| P2 | TASK-16 | Prepare changelog and pull request | `CHANGELOG.md` and PR description | TASK-14, TASK-15, human PR approval | Changelog and PR description prepared; feature branch pushed; PR #1 closed; PR #2 created |

## Task Breakdown

### TASK-00 - Approve Architecture and Resolve Decisions

- Requirements and architecture are approved; record and follow the approved dispositions for DR-01 through DR-03.
- DEC-01 through DEC-13 are resolved and recorded.
- Planning gate is complete; wait for explicit approval before starting implementation.
- Traceability: all FR and AC items.

### TASK-01 - Project Setup

- Maven project setup is not required per user clarification on 2026-12-31.
- Removed `pom.xml`, Maven Wrapper scripts/configuration, Maven-generated `target` output, and Maven build instructions.
- Preserved Java source and TestNG test source.
- Before removal, all 18 URL-validator tests passed using JDK 26 and Maven compiler release 21. A repository build/test runner is no longer configured.

### TASK-02 - Implement Public GitHub URL Validation

- Parse URL input.
- Accept only approved public GitHub URL formats.
- Reject malformed, credential-bearing, and unsupported URLs.
- Avoid network access before validation succeeds.
- Traceability: FR-01, AC01.
- Authorized by explicit human approval; all 18 focused tests passed before removal of the Maven test harness.

### TASK-03 - Define Typed Application Results and Safe Errors

- Define separate metadata, README, Maven, missing-field, and error states.
- Define source status and absence reason for each field.
- Define safe error types for invalid and inaccessible repositories.
- Do not fabricate fallback values.
- Traceability: FR-02 to FR-07, AC02 to AC06.
- Status: Implemented.

### TASK-04 - Implement GitHub Repository Client Adapter

- Implement the hybrid source strategy behind the adapter: REST API for repository name/description; clone for README/Maven files.
- Apply the approved clone timeout/retry policy and the REST API policy: 120-second timeout, up to two transient network/429/5xx retries, bounded backoff, and `Retry-After` within the retry budget.
- Isolate external access behind an adapter.
- Traceability: FR-02 to FR-04, AC02, AC03.
- Status: Implemented.

### TASK-05 - Implement Repository Metadata Extraction

- Extract repository name and description.
- Return `Not Found` for unavailable approved fields.
- Never derive missing values from unrelated content.
- Traceability: FR-02, FR-06, AC02, AC05.
- Status: Implemented.

### TASK-06 - Implement README Extraction

- Select the root-level README using the approved filename precedence.
- Extract approved README content.
- Handle missing and malformed README files.
- Return `Not Found` according to approved contract.
- Traceability: FR-03, FR-06, AC03, AC05.
- Status: Implemented.

### TASK-07 - Implement Maven Dependency Extraction

- Locate root and module `pom.xml` files.
- Extract `groupId`, `artifactId`, `version`, and `scope` from declared dependencies and `dependencyManagement` entries.
- Handle missing `pom.xml`, no dependencies, and malformed metadata.
- Return explicit absence or parse status.
- Traceability: FR-04, FR-06, AC03, AC05.
- Status: Implemented.

### TASK-08 - Implement Secret and Sensitive-Data Filtering

- Implement approved secret categories and redaction rules.
- Filter before report rendering and logging.
- Reject credential-bearing URLs.
- Verify no credentials appear in report, logs, or safe errors.
- Traceability: FR-08, NFR-05, AC07.
- Status: Implemented.

### TASK-09 - Implement Markdown Report Renderer

- Use the approved report template.
- Escape repository content according to Markdown policy.
- Write the report to standard output using the approved report template.
- Include `Not Found` values only for approved missing fields.
- Traceability: FR-05, FR-06, AC04, AC05.
- Status: Implemented.

### TASK-10 - Implement Orchestration and Error Handling

- Coordinate validation, retrieval, extraction, filtering, and rendering.
- Return deterministic success or failure results.
- Prevent partial or fabricated success.
- Expose safe errors.
- Traceability: FR-01 to FR-08, AC01 to AC07.
- Status: Implemented.

### TASK-11 - Implement Partial-Result and `Not Found` Policy

- Apply approved partial-result behavior.
- Ensure missing fields consistently produce `Not Found`.
- Prevent stale or fabricated repository values.
- Traceability: FR-06, AC05.
- Status: Implemented.

### TASK-12 - Add Unit Tests

- Test URL validation.
- Test metadata, README, Maven, and absence behavior.
- Test secret filtering and safe errors.
- Test Markdown rendering and escaping.
- Traceability: all FR and AC items.
- Status: Implemented; the focused TestNG suite passed.

### TASK-13 - Add Integration and Output-Document Tests

- Add controlled public-repository fixtures or isolated GitHub integration tests.
- Verify valid, missing, invalid, inaccessible, timeout, and remote-throttling behavior.
- Verify Markdown content and secret exclusion.
- Traceability: AC01 to AC07.
- Status: Implemented with controlled repository fixtures and adapter stubs; live remote access was not run.

### TASK-14 - Run Verification Suite

- Run build, unit, integration, and output-document checks.
- Capture exact commands and exit codes.
- Check requirement traceability and secret exclusion.
- Record unavailable tools or tests as `Not Found` or `Not Run`.
- Traceability: all FR, NFR, and AC items.
- Status: Complete. Exact commands, test counts, traceability, secret-scan notes, and environment limitations are recorded in `verification-report.md`.

### TASK-15 - Perform Structured Code Review

- Review correctness, security, errors, tests, clarity, DRY, and dependencies.
- Create `review-findings.md`.
- Block Critical or High unresolved findings.
- Status: Complete. CR-01, CR-02, and CR-03 have implementation dispositions in `review-findings.md`; CR-01's symlink tests were skipped by the environment.

### TASK-16 - Prepare Changelog and Pull Request

- Update `CHANGELOG.md`.
- Generate Summary, Changes Made, Test Evidence, Known Limitations, and Reviewer Checklist.
- Do not merge or bypass branch protections.
- Status: Changelog and PR description are prepared. `feature/DEMO-101` is pushed to `origin` with the project diff against `main`. PR #1 was closed and not merged. PR #2 was recreated through the current Copilot Agent Mode session using `gh CLI`; exact Agent Mode UI creation is not demonstrated. No merge was performed.

## Files Expected to Change

Implemented source files are under `src/main/java/com/capstone/docsync/`; focused TestNG tests are under `src/test/java/com/capstone/docsync/`. `review-findings.md`, `verification-report.md`, `CHANGELOG.md`, and the local `pull-request-description.md` draft are complete. The feature branch is pushed and PR #2 is open.

## Verification Commands

The application has no build-system project file. The implementation was compiled directly with `javac --release 21`; tests were compiled and run with TestNG 7.11.0, JCommander 1.83, and SLF4J API 2.0.16 on the classpath.

Latest verification evidence: 46 tests run, 43 passed, 0 failed, and 3 skipped. The suite covered URL parsing, metadata parsing and 429 retries, README precedence, root/module Maven dependencies (including profile entries), secret filtering, sanitized failures, report sections, output failure handling, clone retries, clone timeouts, and Windows read-only cleanup. The skipped tests are the README, root-POM, and module-directory symlink cases; this environment does not permit symlink creation. Live `apache/commons-lang` API, clone, report generation, and cleanup completed with exit 0. Full details are in `verification-report.md`.

Required verification categories:

- Unit tests
- Integration tests
- Build or type-check
- Markdown content validation
- Secret and sensitive-data scan
- Requirement traceability check

## Human Approval Points

1. Approve architecture and review findings.
2. Resolve all blocked decisions.
3. Approve implementation tasks before editing source.
4. Approve code review findings before PR preparation.
5. Approve preparation of changelog and pull-request materials; separately approve any PR creation action.

## Out of Scope

- Private repositories
- User authentication
- Database integration
- Scheduled synchronization
- New requirements not approved in `requirements.md`

## Rollback Strategy

- Revert source changes task-by-task.
- Keep controlled artifacts unchanged unless a decision changes them.
- Remove generated dependencies and test fixtures if a task is aborted.
- Do not publish a pull request if verification or review is incomplete.
