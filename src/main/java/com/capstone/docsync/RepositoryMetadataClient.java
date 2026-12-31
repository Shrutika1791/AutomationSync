package com.capstone.docsync;

import java.io.IOException;

@FunctionalInterface
public interface RepositoryMetadataClient {
    RepositoryMetadata fetch(GitHubRepositoryUrl repository)
            throws RepositoryAccessException, IOException, InterruptedException;
}
