package com.capstone.docsync;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

public class GitHubApiClientTest {
    @Test
    public void parsesMetadataAndJsonEscapes() {
        RepositoryMetadata metadata = GitHubApiClient.parseMetadata(
                "{\"name\":\"docs\\u002dsync\",\"description\":\"line one\\nline two\"}");

        assertEquals(metadata.name(), "docs-sync");
        assertEquals(metadata.description(), "line one\nline two");
    }

    @Test
    public void treatsNullAndMissingFieldsAsUnavailable() {
        RepositoryMetadata metadata = GitHubApiClient.parseMetadata("{\"name\":\"sample\",\"description\":null}");
        RepositoryMetadata missing = GitHubApiClient.parseMetadata("{\"name\":\"sample\"}");
        RepositoryMetadata nestedName =
                GitHubApiClient.parseMetadata("{\"owner\":{\"name\":\"owner-name\"},\"description\":\"demo\"}");

        assertNull(metadata.description());
        assertNull(missing.description());
        assertNull(nestedName.name());
        assertEquals(nestedName.description(), "demo");
    }

    @Test
    public void rejectsMalformedMetadataJson() {
        org.testng.Assert.expectThrows(
                IllegalArgumentException.class,
                () -> GitHubApiClient.parseMetadata("{\"name\":42,\"description\":\"demo\"}"));
    }

    @Test
    public void retriesRateLimitedMetadataRequestsWithinBoundedPolicy() throws Exception {
        AtomicInteger requests = new AtomicInteger();
        AtomicInteger delays = new AtomicInteger();
        GitHubApiClient client = new GitHubApiClient(
                (URI uri, Duration timeout) -> {
                    if (requests.incrementAndGet() == 1) {
                        return new GitHubApiClient.ApiResponse(
                                429, "", Map.of("Retry-After", List.of("0")));
                    }
                    return new GitHubApiClient.ApiResponse(
                            200,
                            "{\"name\":\"sample\",\"description\":\"demo\"}",
                            Map.of());
                },
                duration -> {
                    assertEquals(duration, Duration.ZERO);
                    delays.incrementAndGet();
                });

        RepositoryMetadata metadata = client.fetch(
                GitHubRepositoryUrl.parse("https://github.com/example/sample"));

        assertEquals(metadata.name(), "sample");
        assertEquals(requests.get(), 2);
        assertEquals(delays.get(), 1);
    }

    @Test
    public void failsAfterRetryBudgetForTransientResponses() {
        AtomicInteger requests = new AtomicInteger();
        GitHubApiClient client = new GitHubApiClient(
                (uri, timeout) -> {
                    requests.incrementAndGet();
                    return new GitHubApiClient.ApiResponse(503, "", Map.of());
                },
                duration -> {
                });

        org.testng.Assert.expectThrows(
                RepositoryAccessException.class,
                () -> client.fetch(GitHubRepositoryUrl.parse("https://github.com/example/sample")));

        assertEquals(requests.get(), 3);
    }
}
