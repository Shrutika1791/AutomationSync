---
name: sdlc-phase-gates
description: Enforce ordered SDLC phases and explicit human approval between phases.
---

# SDLC phase gates

Use the workspace's eight phases in order:

1. Requirements
2. Architecture
3. Design Review
4. Implementation Planning
5. Implementation
6. Code Review
7. Verification
8. Pull Request

For each phase:

- Verify the preceding artifact and its approval status before starting.
- Work only within the current phase's output and authorized scope.
- Record evidence, blockers, unresolved decisions, and the phase status.
- Stop after presenting the phase result and request explicit human approval to advance.
- Treat approval of one phase as approval of that phase only.
- Do not infer approval from silence, an artifact existing, or a previous approval.

Do not implement production code before implementation planning is approved and the specific task is authorized. Do not commit, merge, publish, or create a pull request without explicit, action-specific authorization.

If a new instruction conflicts with an approved artifact, stop and ask the user to reconcile the baseline before continuing.
