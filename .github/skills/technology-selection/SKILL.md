---
name: technology-selection
description: Recommend and justify implementation technology from approved requirements and repository evidence.
---

# Technology selection

Make technology recommendations during architecture, not by assumption during requirements or implementation.

1. Extract relevant constraints from approved requirements, including runtime, deployment, interfaces, security, testability, and operational limits.
2. Inspect the repository for existing language, tooling, and integration evidence. Distinguish observed facts from proposals.
3. Compare a small number of credible options against those constraints.
4. State tradeoffs, dependencies, and migration or maintenance implications.
5. Record the recommendation as proposed and request architecture approval before implementation.
6. Use only approved choices in the implementation plan and code.

Do not treat a file format or technology being analyzed as the application's implementation stack. For DEMO-101, Maven POM files are input data; the user clarified that a Maven application project is not required. Respect any explicit approved technology decision in the current architecture baseline and do not silently replace it.
