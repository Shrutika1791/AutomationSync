# Agentic SDLC Pipeline

This workspace contains a GitHub Copilot custom-agent implementation for the **Automated Documentation Sync** capstone.

## Copilot customization

- Custom agents: `.github/agents/`
- Reusable skills: `.github/skills/`
- Workspace hook: `.github/hooks/sdlc-approval-guard.json`

The approval guard asks for confirmation before shell-tool commands that appear to commit, push, merge, tag, or create a pull request. It is a supplemental safeguard only: hook support depends on the active Copilot harness and workspace trust, command matching is best-effort, and it does not enforce phase approval or replace reviewing the proposed action. It requires Node.js on the hook execution host. Review the hook behavior in the target environment before relying on it.

## Start

In Copilot Chat, select `SDLC Orchestrator` and request: `Start the SDLC pipeline and inspect the workspace`.

The pipeline uses these controlled artifacts:

1. `requirements.md`
2. `architecture.md`
3. `design-review.md`
4. `impl-plan.md`
5. Implementation and tests
6. `review-findings.md`
7. `verification-report.md`
8. `CHANGELOG.md` and pull request description

Every phase requires explicit human approval before the next phase starts.

## Run the DEMO-101 CLI

The application uses Java 21 or later and Git on `PATH`. It does not require a Maven application project.

From PowerShell, compile the application into a temporary directory and run it with one canonical public GitHub URL:

```powershell
$classes = Join-Path $env:TEMP "docsync-classes"
New-Item -ItemType Directory -Force $classes | Out-Null
$sources = Get-ChildItem .\src\main\java -Filter *.java -Recurse | ForEach-Object FullName
javac --release 21 -d $classes $sources
java -cp $classes com.capstone.docsync.DocumentationCli https://github.com/octocat/Hello-World
```

Successful reports go to standard output. Invalid input or inaccessible repositories return a non-zero status and a sanitized error without a report. Common credential patterns are redacted; detection is best-effort and cannot guarantee that every sensitive value is found.

## SDLC Workflow

```text
User story
    |
    v
1. Requirements
   Output: requirements.md
    |
    v
[Human approval]
    |
    v
2. Architecture
   Output: architecture.md
    |
    v
[Human approval]
    |
    v
3. Design review
   Output: design-review.md
    |
    v
[Human approval]
    |
    v
4. Implementation planning
   Output: impl-plan.md
    |
    v
[Human approval]
    |
    v
5. Implementation
   Output: source code and tests
    |
    v
[Human approval]
    |
    v
6. Code review
   Output: review-findings.md
    |
    v
[Human approval]
    |
    v
7. Verification
   Output: verification-report.md
    |
    v
[Human approval]
    |
    v
8. Pull request
   Output: CHANGELOG.md and PR description
```
