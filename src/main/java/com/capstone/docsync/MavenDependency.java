package com.capstone.docsync;

public record MavenDependency(
        String pomPath,
        String groupId,
        String artifactId,
        String version,
        String scope,
        boolean dependencyManagement) {
}
