package com.capstone.docsync;

import java.io.IOException;

public interface RepositoryCloner {
    RepositoryCheckout cloneRepository(GitHubRepositoryUrl repository)
            throws RepositoryAccessException, IOException, InterruptedException;

    void cleanup(RepositoryCheckout checkout) throws IOException;
}
