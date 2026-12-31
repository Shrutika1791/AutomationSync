package com.capstone.docsync;

import java.util.List;
import java.util.regex.Pattern;

public final class SensitiveDataFilter {
    private static final String REDACTED = "[REDACTED]";
    private static final Pattern PRIVATE_KEY = Pattern.compile(
            "(?is)-----BEGIN [A-Z0-9 ]*PRIVATE KEY-----.*?-----END [A-Z0-9 ]*PRIVATE KEY-----");
    private static final Pattern CREDENTIAL_URL = Pattern.compile(
            "(?i)\\b(https?://)[^\\s/:@]+:[^\\s/@]+@([^\\s/]+)");
    private static final Pattern ASSIGNED_SECRET = Pattern.compile(
            "(?i)(\\b(?:authorization|token|access[_-]?token|refresh[_-]?token|api[_-]?key|"
                    + "client[_-]?secret|aws[_-]?secret[_-]?access[_-]?key|secret[_-]?key|"
                    + "secret|password|passwd|private[_-]?key)\\b\\s*[:=]\\s*)"
                    + "(?:\"(?:\\\\.|[^\"\\\\\\r\\n])*\"|'(?:\\\\.|[^'\\\\\\r\\n])*'|[^\\s,;]+)");
    private static final Pattern BEARER = Pattern.compile(
            "(?i)(\\bBearer\\s+)[A-Za-z0-9._~+/-]+=*");
    private static final Pattern GITHUB_TOKEN = Pattern.compile(
            "\\b(?:gh[pousr]_[A-Za-z0-9_]{20,}|github_pat_[A-Za-z0-9_]{20,})\\b");
    private static final Pattern AWS_ACCESS_KEY = Pattern.compile("\\bAKIA[0-9A-Z]{16}\\b");
    private static final Pattern JWT = Pattern.compile(
            "\\beyJ[A-Za-z0-9_-]+\\.eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\b");

    public RepositoryDocumentation filter(RepositoryDocumentation documentation) {
        List<MavenDependency> dependencies = documentation.dependencies() == null
                ? null
                : documentation.dependencies().stream()
                        .map(this::filter)
                        .toList();
        return new RepositoryDocumentation(
                filter(documentation.repositoryName()),
                filter(documentation.description()),
                filter(documentation.readme()),
                dependencies);
    }

    private MavenDependency filter(MavenDependency dependency) {
        return new MavenDependency(
                filter(dependency.pomPath()),
                filter(dependency.groupId()),
                filter(dependency.artifactId()),
                filter(dependency.version()),
                filter(dependency.scope()),
                dependency.dependencyManagement());
    }

    private String filter(String value) {
        if (value == null) {
            return null;
        }
        String filtered = PRIVATE_KEY.matcher(value).replaceAll(REDACTED);
        filtered = CREDENTIAL_URL.matcher(filtered).replaceAll("$1" + REDACTED + "@$2");
        filtered = BEARER.matcher(filtered).replaceAll("$1" + REDACTED);
        filtered = ASSIGNED_SECRET.matcher(filtered).replaceAll("$1" + REDACTED);
        filtered = GITHUB_TOKEN.matcher(filtered).replaceAll(REDACTED);
        filtered = AWS_ACCESS_KEY.matcher(filtered).replaceAll(REDACTED);
        return JWT.matcher(filtered).replaceAll(REDACTED);
    }
}
