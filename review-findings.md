# Code Review - DEMO-101

## Status

**Resolved for implementation; verification complete with a documented symlink-test limitation.**

## Review Scope

The initial review examined the implementation and focused TestNG tests against `requirements.md`, `architecture.md`, and the approved `impl-plan.md`. The remediation was implemented afterward; the dispositions below reflect the current code and verification evidence.

## Summary

The implementation follows the approved Java CLI, REST API plus clone, README precedence, Maven extraction, `Not Found`, sanitization, and stdout contracts. All three findings from the initial review have implementation changes and focused regression tests. The final focused suite compiled with `javac --release 21` and reported 42 passed, 0 failed, and 3 skipped.

## Findings

### CR-01 - Untrusted repository symlinks can read files outside the checkout

- **Severity:** High
- **Evidence:** The initial review found that candidate-file checks and reads followed symlinks. The current implementation rejects symlinked README/root POM candidates and verifies module POM real paths remain inside the checkout.
- **Impact:** A public repository can provide a README or module POM symlink that resolves outside the temporary checkout. The application may then read local host files and include extracted content in its report. Best-effort secret redaction does not make that safe.
- **Recommendation:** Reject symlinks or constrain resolved paths to the checkout; add external-target README, root POM, and module symlink tests. Implemented; test execution is limited as noted below.
- **Disposition:** Resolved in code. README candidates and the root POM are checked without following symlinks; module POM real paths must remain beneath the checkout root. The three symlink-specific tests were skipped because this Windows environment cannot create symlinks, so those cases do not have runtime test evidence here.

### CR-02 - Maven dependencies declared in profiles are omitted

- **Severity:** Medium
- **Evidence:** The initial review found profile sections were omitted. The current extractor collects dependencies and dependency-management entries from POM profiles.
- **Impact:** Dependencies declared in root or module POM profiles are absent from the report, so AC03 may be incomplete for repositories that use profile-specific dependencies.
- **Recommendation:** Include profile-level dependency and dependency-management entries or explicitly exclude them from scope. Implemented with a focused fixture test.
- **Disposition:** Resolved. Root and module POM extraction now includes profile dependencies and profile dependency-management entries. The profile fixture test passed.

### CR-03 - Clone retry classification does not cover all transient failures or Retry-After formats

- **Severity:** Medium
- **Evidence:** The initial review found limited transient-message coverage, integer-only `Retry-After` parsing, and no focused timeout/retry tests. The current implementation expands classification and parses numeric and HTTP-date guidance.
- **Impact:** Some transient clone failures may not receive the approved retry treatment, and server retry guidance may not be honored.
- **Recommendation:** Make retry behavior testable and cover transient/permanent failures, timeout, and both retry-guidance formats. Implemented with injected process and sleeper boundaries.
- **Disposition:** Resolved. Clone classification and retry delay parsing cover transient/permanent failures, numeric and HTTP-date `Retry-After`, and bounded timeouts. Injected process and sleeper tests passed for transient retry, permanent failure, and timeout exhaustion.

### CR-04 - Windows cleanup fails on read-only Git pack `.rev` files

- **Severity:** Medium
- **Evidence:** Live `apache/commons-lang` integration reached API metadata, clone, service generation, and report rendering, but cleanup failed with `AccessDeniedException` on a read-only `.git\objects\pack\*.rev` file. The CLI returned a generic repository-access error.
- **Impact:** A successful live repository report could be discarded because temporary checkout cleanup failed on Windows.
- **Recommendation:** Clear DOS read-only attributes before deleting checkout paths, add a focused read-only cleanup regression test, and rerun live integration.
- **Disposition:** Resolved. `GitRepositoryCloner.cleanupDirectory` now clears DOS read-only attributes before deletion. A focused regression test passed. Live `apache/commons-lang` integration then exited 0, `SERVICE_OK=commons-lang`, and `CLEANUP_OK`.

## Verification Notes

- **Tests:** 46 TestNG tests run; 43 passed, 0 failed, and 3 skipped. All skips are symlink tests (README, root POM, and module-directory symlink) because symlink creation is unavailable in this environment.
- **Live integration:** `apache/commons-lang` API metadata, clone, service generation, report rendering, and cleanup completed with exit 0.
- **Dependency safety:** Exact-version GitHub Advisory API queries returned 0 advisories for TestNG 7.11.0, JCommander 1.83, and SLF4J API 2.0.16. No full dependency scanner or manifest is present.
- **Traceability:** FR/AC-to-test mapping and command details are recorded in `verification-report.md`.

## Review Decision

**No open findings.** CR-01 through CR-04 have implementation dispositions. The symlink guard is supported by code-path inspection, but its three dedicated tests could not execute in this environment. See `verification-report.md` for the verification evidence and limitation.
