# Clarification Record - DEMO-101

## Status

**Original transcript not available.** The user provided `not available` for the original Copilot/user clarification questions and responses.

This file is a reconstructed clarification record derived from the approved requirements and resolved decisions. It is not the original conversation and must not be represented as original evidence.

## Source Story

As a software developer, I want to generate technical documentation from a public GitHub repository so that I can reduce manual documentation effort.

The requirements source is recorded in `requirements.md` as:

- Jira ticket: `docs/jira/DEMO-101.md`
- Workspace copy: `.github/agents/Docs/Jira/DEMO-101.md`

The referenced source files were not found in the current workspace, so their exact original contents are `Not Found`.

## Reconstructed Clarifications

| Topic | Reconstructed Clarification | Approved Evidence |
|---|---|---|
| Repository input | Accept canonical HTTPS GitHub URLs only. | `requirements.md` resolved decision |
| Repository scope | Public repositories only; unauthenticated access; private repositories out of scope. | `requirements.md` NFR-01/NFR-02 and out-of-scope section |
| README scope | One root-level README; filename precedence is README.md, README, README.adoc, README.rst. | `requirements.md` resolved decision |
| Maven scope | Root and module POMs, including dependencies and dependencyManagement. | `requirements.md` resolved decision |
| Metadata source | GitHub REST API for name/description; clone for README/Maven. | `requirements.md` resolved decision |
| Report destination | Successful Markdown output to standard output. | `requirements.md` resolved decision |
| Missing fields | Use `Not Found` for approved missing supported fields. | `requirements.md` FR-06/AC05 |
| Partial results | After successful clone, retain valid fields and use `Not Found` for unavailable README/Maven fields. | `requirements.md` partial-result policy |
| Error contract | Invalid/inaccessible errors are sanitized and non-zero; no report. | `requirements.md` error contract |
| Secret filtering | Best-effort common credential patterns; detection limits documented. | `requirements.md` secret-filtering policy |
| Network policy | 120-second timeout, up to two retries, bounded backoff, Retry-After guidance. | `requirements.md` network policies |
| Build/project choice | TestNG; Maven application project not required. | `requirements.md` testing-framework decision |

## Evidence Limitation

The original clarification questions and user responses are `Not Found`. The exact Step 1 Copilot clarification process cannot be demonstrated from the current repository. This reconstructed record improves traceability but does not replace the original transcript.
