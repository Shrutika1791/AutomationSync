# Requirements - DEMO-101

## Status

**Approved - Baseline for DEMO-101**

## Document Source

- Jira ticket: `docs/jira/DEMO-101.md`
- Workspace copy: `.github/agents/Docs/Jira/DEMO-101.md`
- Ticket status: To Do
- Priority: High
- Story points: 5

## User Story

As a software developer, I want to generate technical documentation from a public GitHub repository so that I can reduce manual documentation effort.

## Functional Requirements

- **FR-01:** The system shall accept a public GitHub repository URL. Trace: AC01.
- **FR-02:** The system shall retrieve the repository name and description. Trace: AC02.
- **FR-03:** The system shall extract README information when available. Trace: AC03.
- **FR-04:** The system shall extract Maven dependencies from available repository information. Trace: AC03.
- **FR-05:** The system shall generate a Markdown documentation report. Trace: AC04.
- **FR-06:** The system shall display `Not Found` for missing repository name, description, README information, or Maven dependency information. Trace: AC05.
- **FR-07:** The system shall handle invalid repository URLs and inaccessible repositories without exposing sensitive information. Trace: AC06.
- **FR-08:** The system shall exclude credentials and sensitive information from generated output. Trace: AC07.

## Non-Functional Requirements

- **NFR-01:** Repository input processing shall support public repositories only. Trace: Out of Scope.
- **NFR-02:** Authentication shall not be required or supported. Trace: Out of Scope.
- **NFR-03:** Database integration shall not be used. Trace: Out of Scope.
- **NFR-04:** Scheduled synchronization shall not be implemented. Trace: Out of Scope.
- **NFR-05:** Credentials and sensitive repository content shall not be written to the report or logs. Trace: AC07.

## Input and Output Contracts

- **Input:** A public GitHub repository URL.
- **Expected output:** A Markdown documentation report.
- **Missing values:** Use `Not Found`.
- **Invalid or inaccessible repository:** Return a sanitized error and non-zero CLI status; do not emit a report.

## Acceptance Criteria

- **AC01:** The system accepts a valid GitHub repository URL.
- **AC02:** The system retrieves and reports repository name and description.
- **AC03:** The system extracts README information and Maven dependencies where available.
- **AC04:** The system generates a Markdown documentation report.
- **AC05:** Missing information is displayed as `Not Found`.
- **AC06:** Invalid and inaccessible repositories are handled gracefully.
- **AC07:** Credentials and sensitive information are excluded.

## Assumptions

- Repository access is unauthenticated and public.
- Repository metadata is available through the unauthenticated GitHub REST API; README and Maven files are available by cloning the public repository.
- README information means README content discoverable in the repository.
- Maven dependency information means dependency declarations represented in root or module `pom.xml` files, including `dependencyManagement`.

## Open Decisions

None. Requirement-level decisions are recorded below.

## Resolved Decisions

- **Repository URL format (approved 2026-12-30):** Accept only canonical HTTPS URLs in the form `https://github.com/{owner}/{repo}`.
- **README scope (approved 2026-12-30):** Use one root-level README; do not scan nested folders.
- **README filename precedence (approved 2026-12-30):** Prefer `README.md`, then `README`, `README.adoc`, and `README.rst`, case-insensitively.
- **Maven scope (approved 2026-12-30):** Inspect the root and module `pom.xml` files, including declared dependencies and `dependencyManagement` entries; report `groupId`, `artifactId`, `version`, and `scope`.
- **Metadata source (approved 2026-12-30):** Use the unauthenticated GitHub REST API for repository name and description; clone the repository for README and Maven files.
- **Report destination (approved 2026-12-30):** Write successful Markdown output to standard output.
- **Report structure (approved 2026-12-30):** Include Repository Name, Description, README, and Maven Dependencies sections; show `Not Found` for missing supported fields.
- **Error contract (approved 2026-12-30):** Reject invalid URLs before repository access. Invalid, inaccessible, clone, network, API, and output failures return a sanitized error and non-zero CLI status; no report is emitted.
- **Partial-result policy (approved 2026-12-30):** If cloning succeeds but README or Maven data is missing or cannot be parsed, produce the report with valid fields and show `Not Found` for unavailable fields.
- **Secret filtering policy (approved 2026-12-30):** Detect and redact common credentials, including tokens, API keys, passwords, private keys, and credential-bearing URLs, before rendering or logging. Document detection limits; this does not guarantee detection of every sensitive value.
- **Clone network policy (approved 2026-12-30):** Allow a 120-second timeout per clone attempt and up to two retries for transient failures with bounded backoff; honor remote retry guidance when available.
- **REST API network policy (approved 2026-12-30):** Use a 120-second timeout per request and up to two retries for transient network, HTTP 429, and HTTP 5xx failures with bounded backoff; honor `Retry-After` within the bounded retry budget.
- **Testing framework (approved 2026-12-30):** Use TestNG. A Maven application project is not required (clarified 2026-12-31).
- **Performance target (approved 2026-12-30):** No separate latency target; use the approved bounded remote timeout.

## Out of Scope

- Private repositories
- User authentication
- Database integration
- Scheduled synchronization

## Approval Status

**Approved by the human in the loop on 2026-12-30.** The requirements and acceptance criteria are accepted, and all current decisions are recorded. Explicit human approval is required before beginning implementation.

## Traceability Matrix

| Requirement | Jira Acceptance Criteria | Source |
|---|---|---|
| FR-01 | AC01 | DEMO-101 |
| FR-02 | AC02 | DEMO-101 |
| FR-03, FR-04 | AC03 | DEMO-101 |
| FR-05 | AC04 | DEMO-101 |
| FR-06 | AC05 | DEMO-101 |
| FR-07 | AC06 | DEMO-101 |
| FR-08 | AC07 | DEMO-101 |
