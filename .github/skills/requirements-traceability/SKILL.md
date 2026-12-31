---
name: requirements-traceability
description: Keep source requirements, acceptance criteria, design, code, tests, and verification evidence traceable.
---

# Requirements traceability

Treat `requirements.md` as the functional baseline when it is approved. Preserve requirement and acceptance-criterion identifiers in downstream artifacts.

For each requirement:

- Link the design or component that satisfies it.
- Link planned implementation tasks and tests where those artifacts exist.
- Record verification evidence against the exact acceptance criterion.
- Distinguish an explicit source fact from an assumption, proposal, or unresolved decision.
- Mark missing evidence as `Not Found`, `Not Run`, or `Blocked`; never imply completion.

For DEMO-101, retain FR, NFR, and AC identifiers. In particular, keep the requirements' public-only and unauthenticated scope, canonical HTTPS GitHub URL, metadata/README/Maven extraction behavior, `Not Found` contract, sanitized failures, stdout report, and secret-filtering limits aligned across artifacts.

Do not broaden requirements or resolve an open decision without user approval. If an artifact conflicts with the approved baseline, report the mismatch and stop the dependent work.
