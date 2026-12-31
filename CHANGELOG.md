# Changelog

## Unreleased

### Added

- Java 21 CLI to create Markdown documentation from public GitHub repositories using repository metadata, README content, and Maven dependency declarations.
- Modular API, clone, extraction, filtering, rendering, and orchestration components with focused TestNG coverage.
- Human-gated SDLC workflow assets: custom agents, reusable skills, and an approval-guard hook.
- Verification evidence and dispositions for the initial code-review findings.

### Changed

- Maven dependency extraction now includes profile dependencies and profile dependency-management entries.
- Clone handling now classifies additional transient failures, honors numeric and HTTP-date `Retry-After` guidance within a bounded delay, and has testable timeout/retry behavior.
- README and Maven POM extraction rejects paths that can escape the repository checkout through symlinks.
- Workspace documentation reflects the approved decision not to use a Maven application project.

### Removed

- Maven application-project and wrapper scaffolding, which is not required for this Java CLI.
