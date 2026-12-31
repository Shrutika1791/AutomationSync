package com.capstone.docsync;

import java.util.List;

public record RepositoryDocumentation(
        String repositoryName,
        String description,
        String readme,
        List<MavenDependency> dependencies) {
    public RepositoryDocumentation {
        dependencies = dependencies == null ? null : List.copyOf(dependencies);
    }
}
