package com.capstone.docsync;

import java.util.List;

public final class MarkdownReportRenderer {
    private static final String NOT_FOUND = "Not Found";

    public String render(RepositoryDocumentation documentation) {
        StringBuilder report = new StringBuilder("# Repository Documentation\n\n");
        report.append("## Repository Name\n\n")
                .append(formatText(documentation.repositoryName()))
                .append("\n\n## Description\n\n")
                .append(formatText(documentation.description()))
                .append("\n\n## README\n\n")
                .append(formatReadme(documentation.readme()))
                .append("\n\n## Maven Dependencies\n\n")
                .append(formatDependencies(documentation.dependencies()))
                .append('\n');
        return report.toString();
    }

    private static String formatText(String value) {
        return isMissing(value) ? NOT_FOUND : fenced(value, "text");
    }

    private static String formatReadme(String value) {
        return isMissing(value) ? NOT_FOUND : fenced(value, "markdown");
    }

    private static String formatDependencies(List<MavenDependency> dependencies) {
        if (dependencies == null || dependencies.isEmpty()) {
            return NOT_FOUND;
        }
        StringBuilder content = new StringBuilder();
        for (MavenDependency dependency : dependencies) {
            content.append(dependency.dependencyManagement()
                            ? "dependencyManagement"
                            : "dependency")
                    .append(" (").append(dependency.pomPath()).append(")\n")
                    .append("  groupId: ").append(show(dependency.groupId())).append('\n')
                    .append("  artifactId: ").append(show(dependency.artifactId())).append('\n')
                    .append("  version: ").append(show(dependency.version())).append('\n')
                    .append("  scope: ").append(show(dependency.scope())).append("\n\n");
        }
        return fenced(content.toString().stripTrailing(), "text");
    }

    private static String fenced(String content, String language) {
        int longestFence = longestBacktickRun(content);
        String fence = "`".repeat(Math.max(3, longestFence + 1));
        return fence + language + "\n" + content + (content.endsWith("\n") ? "" : "\n") + fence;
    }

    private static int longestBacktickRun(String content) {
        int longest = 0;
        int current = 0;
        for (int index = 0; index < content.length(); index++) {
            if (content.charAt(index) == '`') {
                current++;
                longest = Math.max(longest, current);
            } else {
                current = 0;
            }
        }
        return longest;
    }

    private static boolean isMissing(String value) {
        return value == null || value.isBlank();
    }

    private static String show(String value) {
        return isMissing(value) ? NOT_FOUND : value;
    }
}
