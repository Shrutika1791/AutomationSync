# Dependency Safety Report - DEMO-101

## Scope

The repository does not contain a Maven application project or dependency manifest. The local TestNG run used:

- TestNG 7.11.0
- JCommander 1.83
- SLF4J API 2.0.16

## Check Performed

GitHub Advisory API exact-version queries were run for the three local test dependency coordinates:

```text
MAVEN:org.testng:testng@7.11.0
MAVEN:com.beust:jcommander@1.83
MAVEN:org.slf4j:slf4j-api@2.0.16
```

Each exact-version query returned:

```text
0 advisories
```

## Result

**No advisory was returned by the exact-version GitHub Advisory API queries.**

This result does not prove that the dependencies are free of every vulnerability. It is not a full dependency scanner and does not replace a manifest-based Software Composition Analysis scan.

## Limitation

- No Maven application project or dependency manifest is present by approved design.
- No standalone dependency analyzer or vulnerability scanner is configured.
- A full transitive dependency scan is `Not Found`.
- The exact-version advisory check is retained as the available known-vulnerability check.
