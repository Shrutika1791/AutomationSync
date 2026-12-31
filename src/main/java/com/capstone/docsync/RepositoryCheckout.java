package com.capstone.docsync;

import java.nio.file.Path;

public record RepositoryCheckout(Path workingDirectory, Path repositoryDirectory) {
}
