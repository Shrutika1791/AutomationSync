# Design Review - DEMO-101

## Status

**Review Complete - Implementation Verification Pending**

## Review Scope

This review assesses `architecture.md` against `requirements.md` before production code is written.

## Review Summary

The approved modular architecture is suitable for the stated scope because it requires no database, persistent service, authentication, or scheduled synchronization. Human-approved choices cover language, hybrid repository access, URL format, README selection, Maven scope, report structure, partial-result/error policies, clone and REST API network limits, and TestNG.

Human-approved decisions are recorded in the finding dispositions and the approved decisions section below.

## Findings

| ID | Severity | Area | Evidence | Impact | Recommendation | Disposition |
|---|---|---|---|---|---|---|
| DR-01 | Critical | Error contract | `architecture.md` left failure outcomes open. | Tests cannot verify AC06 deterministically. | Define status, output, exit code, and safe error message. | Resolved by human approval on 2026-12-30: invalid input and clone/network/API/output failures return a sanitized error and non-zero CLI status; no report is emitted. |
| DR-02 | Critical | Secret filtering | `architecture.md` lacked an approved credential scope and redaction policy. | Secrets may appear in reports or logs. | Define explicit credential categories and document detection limits. | Resolved by human approval on 2026-12-30: redact common credentials before rendering/logging; document detection limits. Implementation verification remains required. |
| DR-03 | High | GitHub access | Architecture previously left REST API versus repository clone unresolved. | Component interfaces and integration tests could not be finalized. | Choose and document retrieval strategy. | Resolved by human approval on 2026-12-30: use unauthenticated REST API for repository name/description and clone public repositories for README/Maven files. Implementation verification remains required. |
| DR-04 | High | README extraction | Root-level README scope and filename precedence are approved. | Extraction behavior still requires implementation verification. | Implement the approved precedence and test missing-file behavior. | Resolved by human approval on 2026-12-30: root-level only; prefer `README.md`, then `README`, `README.adoc`, and `README.rst`, case-insensitively. |
| DR-05 | High | Maven extraction | Root and module scope and dependency fields are selected. | Parsing and field extraction still require verification. | Implement the approved scope and test it against fixtures. | Resolved by human approval on 2026-12-30: inspect root and module POMs, including `dependencyManagement`, and report `groupId`, `artifactId`, `version`, and `scope`. |
| DR-06 | High | Output contract | Standard output and the report sections are approved. | Output still requires implementation verification. | Implement and test the approved report structure. | Resolved by human approval on 2026-12-30: include Repository Name, Description, README, and Maven Dependencies sections; use `Not Found` for missing supported fields. |
| DR-07 | High | Partial failures | Partial-report behavior was not defined. | A missing README or `pom.xml` could fail the entire report or produce fabricated success. | Use explicit per-field absence and preserve valid extracted data. | Resolved by human approval on 2026-12-30: after a successful clone, report valid fields and use `Not Found` for missing or unparseable README/Maven fields. |
| DR-08 | High | Remote timeouts and retries | Clone and REST API operations need bounded behavior. | Calls may hang or fail unpredictably. | Define bounded timeout, retry, and rate-limit behavior for each remote operation. | Resolved by human approval on 2026-12-30: clone and REST API attempts have a 120-second timeout and up to two retries with bounded backoff; API retries cover transient network, HTTP 429, and HTTP 5xx failures and honor `Retry-After` within the retry budget. |
| DR-09 | Medium | NFR measurement | No separate performance target is defined. | There is no independent latency threshold for performance verification. | Add measurable targets or explicitly mark them out of scope. | Resolved by human approval on 2026-12-30: no separate latency target; use the approved bounded remote timeout. |
| DR-10 | Medium | Traceability | Component responsibilities are mapped, but implementation symbols and test IDs are not yet defined. | Traceability will weaken during implementation. | Preserve FR/AC IDs in implementation and test names or traceability tables. | Addressed in the approved implementation plan; verify during implementation and code review. |
| DR-11 | Medium | Temporary data | The architecture permits temporary repository data but does not define lifetime or cleanup. | Sensitive or large repository content could remain locally after processing. | Use ephemeral in-memory or narrowly scoped temporary data and document cleanup. | Addressed by the architecture's temporary-data cleanup guidance; verify during implementation. |
| DR-12 | Low | Technology ambiguity | Java, JDK version, and build tooling were unresolved. | Planning could not produce exact build and test commands. | Select the JDK version and test tooling. | Resolved by human approval on 2026-12-30: Java 21 LTS and TestNG. Maven application project not required per user clarification on 2026-12-31. |

## Agreed Design Decisions

The following decisions are supported by `requirements.md` or were explicitly approved by the human in the loop:

| Decision | Evidence | Rationale |
|---|---|---|
| DD-01: Public repositories only | FR/NFR out-of-scope statements | Private repositories are excluded. |
| DD-02: No user authentication | Requirements explicitly exclude authentication | Credential-bearing access is not an approved capability. |
| DD-03: No database | Requirements explicitly exclude database integration | Persistence is not required by the architecture. |
| DD-04: No scheduled synchronization | Requirements explicitly exclude scheduled synchronization | Execution is on demand. |
| DD-05: Missing supported fields use `Not Found` | FR-06, AC05 | Missing repository information must not be fabricated. |
| DD-06: Secrets are excluded from output and logs | FR-08, NFR-05, AC07 | Sensitive values must not be returned or persisted in reports/logs. |
| DD-07: Invalid URLs fail before repository access | FR-01, AC01 and security boundary principle | Prevents unnecessary external access and unsafe input processing. |
| DD-08: Parsing failures are isolated by component | FR-02 to FR-05, AC02 to AC04 | Metadata, README, Maven, and rendering concerns remain independently testable. |
| DD-09: Invalid and inaccessible repository failures return a sanitized error, non-zero CLI status, and no report | Human approval on 2026-12-30 | Establishes the error contract while preserving the no-fabricated-report requirement. |
| DD-10: Common credentials are redacted before rendering or logging; detection limits are documented | Human approval on 2026-12-30 | Defines the approved filtering policy without claiming perfect detection. |
| DD-11: Java is the implementation language | Human approval on 2026-12-30 | Sets the implementation language. |
| DD-12: Use the unauthenticated REST API for repository metadata and clone public repositories for README/Maven files | Human approval on 2026-12-30 | Separates metadata retrieval from file retrieval; implementation and cleanup still require verification. |
| DD-13: Accept canonical HTTPS GitHub repository URLs only | Human approval on 2026-12-30 | Constrains URL validation to `https://github.com/{owner}/{repo}`. |
| DD-14: Use one root-level README and do not scan nested folders | Human approval on 2026-12-30 | Defines the search scope; filename precedence is specified in DD-18. |
| DD-15: Inspect root and module POMs, including declared dependencies and `dependencyManagement` | Human approval on 2026-12-30 | Defines Maven extraction scope. |
| DD-16: Write successful Markdown reports to standard output | Human approval on 2026-12-30 | Establishes the output destination. |
| DD-17: Use Java 21 LTS and TestNG | Human approval on 2026-12-30 | Establishes runtime and test framework; Maven application project is not required per user clarification on 2026-12-31. |
| DD-18: Prefer root README files in the order `README.md`, `README`, `README.adoc`, `README.rst` | Human approval on 2026-12-30 | Gives deterministic precedence among supported root variants. |
| DD-19: Use the approved four-section Markdown report and `Not Found` for missing supported fields | Human approval on 2026-12-30 | Defines report content while leaving implementation details to verification. |
| DD-20: Emit no report and return a sanitized error with non-zero CLI status for clone, network, API, and output failures | Human approval on 2026-12-30 | Prevents transport/output failures from being treated as report success. |
| DD-21: Emit partial reports with `Not Found` for unavailable README/Maven fields after successful cloning | Human approval on 2026-12-30 | Preserves valid extracted data when field-level extraction is incomplete. |
| DD-22: Report Maven `groupId`, `artifactId`, `version`, and `scope` | Human approval on 2026-12-30 | Defines the dependency fields for declared and managed dependencies. |
| DD-23: Use a 120-second timeout per clone attempt and up to two transient retries with bounded backoff | Human approval on 2026-12-30 | Bounds clone operations and allows transient failures to recover; honor remote retry guidance. |
| DD-24: Use TestNG | Human approval on 2026-12-30 | Defines the test framework; no Maven build runner is configured. |
| DD-25: No separate performance target | Human approval on 2026-12-30 | Keeps performance scope bounded by the approved remote timeout rather than adding an independent latency threshold. |
| DD-26: Apply the bounded retry policy to REST API requests, including transient network/429/5xx failures and `Retry-After` | Human approval on 2026-12-30 | Defines metadata API timeout and rate-limit handling within the same bounded retry budget. |

## Required Architecture Updates

The architecture should include:

1. A typed repository extraction result with separate metadata, README, Maven, and error fields.
2. A pre-filter credential check before repository content is passed to rendering.
3. No persistent storage or credential cache.
4. Failure isolation for GitHub access, README extraction, Maven extraction, and report writing.
5. Traceability IDs in component interfaces and tests.

## Architecture Change Record

The following changes were applied to `architecture.md` after this review:

- Added an explicit typed repository extraction result.
- Added credential-bearing URL rejection.
- Added pre-render secret filtering.
- Added temporary-data cleanup guidance.
- Recorded approved choices for Java, hybrid REST API/clone access, URL format, extraction scope, README precedence, and stdout report structure.
- Recorded the approved partial-result and failure policies.
- Recorded the approved clone and REST API timeout/retry policies, TestNG, and no separate performance target.

## Risk Assessment

| Risk | Severity | Status |
|---|---|---|
| Error contract | Critical | Resolved by human decision; implementation verification pending |
| Secret-redaction policy | Critical | Approved by human; implementation verification pending |
| Hybrid REST API and clone strategy | High | Approved by human; implementation verification pending |
| Maven parsing accuracy | High | Approved scope and fields; implementation verification pending |
| README selection | High | Approved; implementation verification pending |
| REST API availability and rate limiting | High | Bounded by approved timeout/retry policy; implementation verification pending |
| Clone availability and throttling | High | Bounded by approved timeout/retry policy; implementation verification pending |
| Report structure | High | Approved; implementation verification pending |
| Partial-result policy | High | Approved; implementation verification pending |
| Overengineering | Low | Mitigated by modular CLI architecture |

## Approval Gate

The architecture baseline and current design decisions were approved by the human in the loop on 2026-12-30. Implementation verification has not begun.

The implementation plan was approved for TASK-01 and TASK-02. The user later clarified that no Maven application project is required; its build scaffolding has been removed. A non-Maven build/test approach has not been selected.

## Next Phase

Select a non-Maven build/test approach only if one is needed for later implementation tasks.
