# Architecture - DEMO-101

## Status

**Approved - Baseline for DEMO-101**

## Scope

This architecture supports automated Markdown documentation generation from public GitHub repositories. It implements the approved functional baseline in `requirements.md` and explicitly excludes private repositories, authentication, database integration, and scheduled synchronization.

## Architecture Goals

- Accept and validate public GitHub repository URLs.
- Retrieve repository metadata, README content, and Maven build metadata.
- Generate deterministic Markdown documentation.
- Display `Not Found` for unavailable supported information.
- Gracefully handle invalid URLs and inaccessible repositories.
- Exclude credentials and sensitive information from reports and logs.

## Recommended Architecture

Use a small modular CLI architecture with separations between input validation, GitHub access, repository analysis, sensitive-data filtering, Markdown rendering, and error handling.

This architecture is recommended because the requirements do not demand a database, persistent service, scheduled synchronization, or authentication. It minimizes infrastructure, keeps external GitHub access isolated, and makes unit and integration testing straightforward.

## Technology Choice

The human approved Java 21 LTS, TestNG, and a hybrid GitHub access strategy on 2026-12-30: use the unauthenticated REST API for repository metadata and clone public repositories for files. The user later clarified that a Maven application project is not required; do not include Maven build scaffolding.

Recommended category choices:

- **Command-line interface:** A CLI that returns a non-zero status for invalid or inaccessible repository failures.
- **Language:** Java 21 LTS. A Maven build project is not required.
- **GitHub access:** Use the unauthenticated REST API for repository name and description; clone public repositories for README and Maven files through an isolated repository client.
- **README and Maven parsing:** Filesystem or text parsing after repository content is retrieved.
- **Markdown rendering:** A dedicated template or structured text renderer.
- **Testing:** TestNG unit tests for parsers and boundaries, integration tests for GitHub access, and output-document tests; no Maven build project.

## Component Diagram

```text
[Developer / CLI caller] --> [URL and Input Validator]
    --> [Documentation Orchestrator] --> [GitHub Repository Client]

[GitHub Repository Client] -- REST API --> [Public GitHub API]
[Public GitHub API] --> [Repository Metadata Extractor] --+
[GitHub Repository Client] -- clone --> [Public GitHub Repository]
[Public GitHub Repository] --> [README Extractor] ----------+
[Public GitHub Repository] --> [Maven Dependency Extractor]-+--> [Not Found Resolver]

[Not Found Resolver] --> [Secret and Sensitive Data Filter]
    --> [Markdown Report Renderer] --> [Markdown Report on stdout]

Failure paths:
- Invalid URL from the URL and Input Validator
- Failure result from the Documentation Orchestrator
- API, network, or parsing failure from the GitHub client or extractors
- Output failure from the Markdown Report Renderer

All failure paths:
[Error Handler] -- Safe error --> [Graceful Error]
```

## Data Flow

1. The caller supplies a public GitHub repository URL.
2. The URL and input validator accepts only canonical HTTPS GitHub repository URLs.
3. The documentation orchestrator creates a repository extraction request.
4. The repository client gets name and description from the unauthenticated REST API and clones the repository for files.
5. Dedicated extractors obtain repository name and description, README information, and Maven dependencies.
6. Missing supported fields are passed to the `Not Found` resolver.
7. The sensitive-data filter removes credentials and prohibited content.
8. The Markdown renderer produces the final report.
9. Retrieval, parsing, timeout, and output failures are converted into safe application errors.

## Key Components

| Component | Responsibility | Requirements |
|---|---|---|
| URL and Input Validator | Parse and validate repository input; reject malformed URLs and unsupported repository types. | FR-01, AC01 |
| Documentation Orchestrator | Coordinate retrieval, extraction, filtering, rendering, and error handling. | FR-02 to FR-07 |
| GitHub Repository Client | Get name and description from the unauthenticated REST API; clone public repositories for README and Maven files through an isolated adapter. | FR-02 to FR-04, AC02, AC03 |
| Repository Metadata Extractor | Extract repository name and description and return missing values explicitly. | FR-02, FR-06, AC02, AC05 |
| README Extractor | Retrieve and extract approved README content or report that it is unavailable. | FR-03, FR-06, AC03, AC05 |
| Maven Dependency Extractor | Extract dependencies from approved Maven build metadata or report that they are unavailable. | FR-04, FR-06, AC03, AC05 |
| Secret and Sensitive Data Filter | Remove credentials and prohibited sensitive content before report or log output. | FR-08, NFR-05, AC07 |
| Not Found Resolver | Apply the `Not Found` contract consistently to supported missing fields. | FR-06, AC05 |
| Markdown Report Renderer | Render report structure and escaped repository content as Markdown. | FR-05, AC04 |
| Error Handler | Translate invalid input and API, network, parsing, and output failures into safe errors. | FR-07, AC06 |

## Interfaces

### Input

- Public GitHub repository URL.
- Accepted URL format: `https://github.com/{owner}/{repo}` only.
- Successful report destination: standard output.

### Internal Repository Result

The result structure should separate:

- Repository name
- Repository description
- README content or absence
- Maven dependency data or absence
- Extraction errors
- Sensitive-data filtering status
- A per-field source status
- A per-field absence reason

The repository result should be typed or validated at the boundary. It must not use fabricated fallback values.

Each unavailable supported field should carry an explicit absence reason. The architecture does not define values that are not present in source data.

### Output

- Markdown report on success.
- `Not Found` for approved missing supported fields.
- For invalid or inaccessible repositories, a sanitized error and non-zero CLI status; no report is produced.
- No credentials or prohibited sensitive content in reports or logs.

## Error Handling Strategy

- Invalid URLs fail before any repository access.
- Invalid URLs and inaccessible repositories return a sanitized error and non-zero CLI status; no report is produced.
- Clone, network, API, and report-output failures return a sanitized error and non-zero CLI status; no report is emitted.
- Clone and REST API requests use the approved 120-second per-attempt timeout and up to two transient retries with bounded backoff. REST API retries include HTTP 429 and 5xx responses and honor `Retry-After` within the retry budget.
- README or Maven parsing failures are isolated; when cloning succeeds, the report uses `Not Found` for the unavailable field and retains valid fields.
- Missing fields use `Not Found` where that behavior is approved.
- Output failures are reported explicitly and never represented as successful report generation.

## Security Architecture

- Use unauthenticated public repository access.
- Do not store or log credentials.
- Reject credential-bearing URLs.
- Detect and redact common credentials, including tokens, API keys, passwords, private keys, and credential-bearing URLs, before rendering or logging.
- Document detection limits; do not claim that every sensitive value will be detected.
- Reject credential-bearing repository URLs before network access.
- Filter repository content before passing it to the Markdown renderer.
- Do not cache credentials or repository secrets.
- Escape repository content when rendering Markdown.
- Do not add authentication or private-repository access.
- Return sanitized errors without upstream credentials or sensitive infrastructure details.

## Data Persistence

No database or persistent application storage is included. Temporary repository or API data may exist only when required for parsing and must not contain credentials.
Temporary data must be in-memory or use a narrowly scoped temporary location with cleanup at the end of processing.
Credential-bearing values must be rejected or removed before temporary storage.

## Testing Architecture

- Unit tests for URL validation and all extractors.
- Unit tests for `Not Found` resolution and sensitive-data filtering.
- Integration tests for public GitHub access with controlled fixtures or an isolated test adapter.
- Markdown output tests for structure, escaping, missing fields, and secret exclusion.
- Error tests for invalid URLs, inaccessible repositories, timeouts, parsing failures, and output failures.

## Alternatives Considered

| Alternative | Why Rejected or Deferred |
|---|---|
| Monolithic script | Less separation of GitHub access, parsing, filtering, and rendering. |
| Persistent API service | Not justified because no database or scheduled service is in scope. |
| User authentication | Explicitly out of scope. |
| Database storage | Explicitly out of scope. |
| Scheduled synchronization | Explicitly out of scope. |

## Open Architecture Decisions

None. Implementation verification and phase approval remain pending.

## Approved Decisions

- **Error contract (approved 2026-12-30):** Reject invalid URLs before access. Invalid, inaccessible, clone, network, API, and output failures return a sanitized error and non-zero CLI status; no report is emitted.
- **Partial-result policy (approved 2026-12-30):** After a successful clone, missing or unparseable README/Maven data produces a partial report with `Not Found` for unavailable fields and valid fields retained.
- **Secret filtering policy (approved 2026-12-30):** Redact common credentials before rendering or logging and document detection limits.
- **Implementation language (approved 2026-12-30):** Java.
- **Runtime (approved 2026-12-30):** JDK 21 LTS.
- **Build project (clarified 2026-12-31):** A Maven application project is not required; Maven build scaffolding was removed.
- **Repository access strategy (approved 2026-12-30):** Use the unauthenticated REST API for repository name/description and clone public repositories for README/Maven files.
- **Repository URL format (approved 2026-12-30):** Accept only canonical HTTPS URLs in the form `https://github.com/{owner}/{repo}`.
- **README selection (approved 2026-12-30):** Use one root-level README, preferring `README.md`, then `README`, `README.adoc`, and `README.rst`, case-insensitively.
- **Maven scope (approved 2026-12-30):** Inspect root and module `pom.xml` files, including declared dependencies and `dependencyManagement` entries; report `groupId`, `artifactId`, `version`, and `scope`.
- **Report destination (approved 2026-12-30):** Write successful Markdown output to standard output.
- **Report structure (approved 2026-12-30):** Include Repository Name, Description, README, and Maven Dependencies sections; show `Not Found` for missing supported fields.
- **Network policy (approved 2026-12-30):** Use a 120-second timeout per clone/API attempt and up to two transient retries with bounded backoff; API retries include HTTP 429/5xx and honor `Retry-After` within the retry budget.
- **Testing framework (approved 2026-12-30):** TestNG.
- **Performance target (approved 2026-12-30):** No separate latency target; use the bounded remote timeout.

## Requirements Traceability

| Architecture Area | Requirements | Acceptance Criteria |
|---|---|---|
| URL validation | FR-01 | AC01 |
| Metadata extraction | FR-02 | AC02 |
| README and Maven extraction | FR-03, FR-04 | AC03 |
| Markdown generation | FR-05 | AC04 |
| Missing-field behavior | FR-06 | AC05 |
| Failure handling | FR-07 | AC06 |
| Secret exclusion | FR-08, NFR-05 | AC07 |
| Public-only scope | NFR-01 | Out of Scope |

## Approval Status

**Approved by the human in the loop on 2026-12-30.** The architecture is accepted as the baseline. Unresolved decisions remain open; this approval does not authorize implementation until they are resolved.

