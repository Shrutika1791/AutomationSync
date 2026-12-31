package com.capstone.docsync;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public final class DocumentationService {
    private final RepositoryMetadataClient metadataClient;
    private final RepositoryCloner repositoryCloner;
    private final ReadmeExtractor readmeExtractor;
    private final MavenDependencyExtractor dependencyExtractor;
    private final SensitiveDataFilter sensitiveDataFilter;

    public DocumentationService(
            RepositoryMetadataClient metadataClient,
            RepositoryCloner repositoryCloner) {
        this(
                metadataClient,
                repositoryCloner,
                new ReadmeExtractor(),
                new MavenDependencyExtractor(),
                new SensitiveDataFilter());
    }

    DocumentationService(
            RepositoryMetadataClient metadataClient,
            RepositoryCloner repositoryCloner,
            ReadmeExtractor readmeExtractor,
            MavenDependencyExtractor dependencyExtractor,
            SensitiveDataFilter sensitiveDataFilter) {
        this.metadataClient = metadataClient;
        this.repositoryCloner = repositoryCloner;
        this.readmeExtractor = readmeExtractor;
        this.dependencyExtractor = dependencyExtractor;
        this.sensitiveDataFilter = sensitiveDataFilter;
    }

    public RepositoryDocumentation generate(GitHubRepositoryUrl repository)
            throws RepositoryAccessException, IOException, InterruptedException {
        RepositoryMetadata metadata = metadataClient.fetch(repository);
        RepositoryCheckout checkout = repositoryCloner.cloneRepository(repository);
        try {
            String readme = readReadme(checkout.repositoryDirectory()).orElse(null);
            List<MavenDependency> dependencies =
                    dependencyExtractor.extract(checkout.repositoryDirectory()).orElse(null);
            return sensitiveDataFilter.filter(new RepositoryDocumentation(
                    metadata.name(),
                    metadata.description(),
                    readme,
                    dependencies));
        } finally {
            repositoryCloner.cleanup(checkout);
        }
    }

    private Optional<String> readReadme(Path repositoryDirectory) {
        try {
            return readmeExtractor.extract(repositoryDirectory);
        } catch (IOException exception) {
            return Optional.empty();
        }
    }
}
