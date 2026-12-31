---
name: verification-evidence
description: Report reproducible verification evidence, exact outcomes, and limitations without overstating success.
---

# Verification evidence

Use the repository's existing tools and the smallest commands that cover the change.

For each check, record:

- Purpose and requirement or acceptance criterion covered.
- Exact command or inspection performed.
- Exact exit code or observed result.
- Pass, fail, blocked, or not-run status.
- Relevant limitations and environment details.

Do not invent test results, claim a command passed when it was unavailable, or treat a document review as execution evidence. Mark unavailable checks `Not Found` or `Not Run` and explain why. Report failures explicitly; do not make unrelated changes to hide them.

For DEMO-101, verify the approved missing-field behavior, sanitized error contract, report sections and stdout destination, and exclusion of credentials. Document that secret detection has limits; never claim it catches every secret.
