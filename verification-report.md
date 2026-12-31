# Verification Report - DEMO-101

## Status

**Step 7 verification complete.**

## Scope and Environment

- Production and test sources were compiled for Java 21 using the installed JDK.
- Tests ran with TestNG 7.11.0, JCommander 1.83, and SLF4J API 2.0.16 from the local dependency cache. No build-system project or dependency manifest was added.
- The controlled test run used API/process adapters and local repository fixtures. A separate live GitHub API and clone run was performed against `apache/commons-lang`.

## Commands and Results

The following equivalent PowerShell steps were run from the workspace. Temporary class and TestNG output directories were removed after the run.

```powershell
$sources = Get-ChildItem .\src\main\java -Filter *.java -Recurse | ForEach-Object FullName
javac --release 21 -d $classes $sources
```

```powershell
$tests = Get-ChildItem .\src\test\java -Filter *.java -Recurse | ForEach-Object FullName
javac --release 21 -cp "$classes;$testng;$jcommander;$slf4j" -d $classes $tests
$testOutput = Join-Path $classes "test-output"
java -cp "$classes;$testng;$jcommander;$slf4j" org.testng.TestNG `
  -d $testOutput `
  -testclass com.capstone.docsync.GitHubRepositoryUrlTest,com.capstone.docsync.GitHubApiClientTest,com.capstone.docsync.GitRepositoryClonerTest,com.capstone.docsync.ReadmeExtractorTest,com.capstone.docsync.MavenDependencyExtractorTest,com.capstone.docsync.SensitiveDataFilterTest,com.capstone.docsync.DocumentationServiceTest
```

- Main-source compilation: passed.
- Test-source compilation: passed.
- TestNG: 46 total; 43 passed, 0 failed, 3 skipped. TestNG returned exit code 2 because of the skips.
- Targeted cleanup regression: 7 total; 7 passed, 0 failed, 0 skipped.
- Live public repository integration: `https://github.com/apache/commons-lang` exited 0. API metadata, clone, service generation, report rendering, and cleanup completed.
- Live report quality check: Repository Name, Description, README, and Maven Dependencies sections were present; report length 8,659 characters.
- Exact-version GitHub Advisory API queries for TestNG 7.11.0, JCommander 1.83, and SLF4J API 2.0.16 each returned 0 advisories.
- Skipped tests: `doesNotReadRootReadmeSymlinkOutsideCheckout`, `rejectsRootPomSymlinkOutsideCheckout`, and `rejectsModuleDirectorySymlinkOutsideCheckout`. Windows did not permit symlink creation in this environment. These cases are not counted as passing tests.

## Requirement and Acceptance-Criteria Traceability

| Requirement | Evidence |
|---|---|
| FR-01 / AC01 - accept a valid public GitHub URL | `GitHubRepositoryUrlTest`; `DocumentationServiceTest` validation cases |
| FR-02 / AC02 - retrieve repository name and description | `GitHubApiClientTest`; `DocumentationServiceTest` |
| FR-03 / AC03 - extract README information | `ReadmeExtractorTest`; `DocumentationServiceTest` |
| FR-04 / AC03 - extract Maven dependencies | `MavenDependencyExtractorTest`, including root/module and profile dependency cases |
| FR-05 / AC04 - generate Markdown documentation | `DocumentationServiceTest` report-section/output assertions |
| FR-06 / AC05 - show `Not Found` for missing information | extractor and `DocumentationServiceTest` absence cases |
| FR-07 / AC06 - handle invalid/inaccessible repositories safely | URL, API, clone retry/timeout, and service failure tests |
| FR-08 / AC07; NFR-05 - exclude sensitive information | `SensitiveDataFilterTest`; service redaction test |
| NFR-01 through NFR-04 - public-only, unauthenticated, no database, no scheduling | Scope confirmed against approved requirements and architecture; no such features were added |

## Review-Finding Verification

- **CR-01:** README candidates and root POM files are rejected when symlinked. Module POM paths are checked to remain under the resolved checkout root. The three dedicated symlink tests were skipped as noted above; implementation guards were inspected, but those test paths lack runtime evidence in this environment.
- **CR-02:** Profile dependencies and profile dependency-management entries are extracted; the focused profile fixture test passed.
- **CR-03:** Clone retry classification, numeric and HTTP-date `Retry-After`, bounded delays, permanent-failure behavior, retry exhaustion, and timeout handling have focused tests; they passed.
- **CR-04:** Live integration exposed Windows cleanup failure on a read-only Git pack `.rev` file. Cleanup now clears DOS read-only attributes before deletion; focused regression and live cleanup passed.

## Output and Sensitive-Data Checks

- The focused report tests passed for the approved report sections and missing-value behavior.
- A targeted scan for common credential patterns matched only intentional fake-secret fixtures in test sources. No matching credential material was found in production source or documentation. This pattern scan is not a guarantee of detecting every sensitive value.
- Live `apache/commons-lang` report generation completed with exit 0. Report sections and content quality were checked.

## Not Run / Limitations

- Live GitHub API access and public repository cloning were run against `apache/commons-lang`; the run completed successfully.
- The three symlink tests could not run because symlink creation was unavailable.
- No standalone dependency or vulnerability scanner is configured. Exact-version advisory queries are documented in `dependency-safety-report.md`; no full transitive scan claim is made.
- The SLF4J runtime emitted the warning that no logging provider is configured; this did not fail compilation or tests.

## Verification Decision

Compilation and all executable tests passed with no test failures. Live `apache/commons-lang` integration completed with exit 0 and cleanup succeeded after the Windows read-only cleanup fix. CR-01 through CR-04 have implementation dispositions documented in `review-findings.md`. The symlink-specific test limitation remains explicit. Step 7 is complete; Step 8 remains gated on explicit human approval.
