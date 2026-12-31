package com.capstone.docsync;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

public class DocumentationServiceTest {
    @Test
    public void generatesSanitizedReportAndCleansTemporaryCheckout() throws Exception {
        Path root = Files.createTempDirectory("docsync-service-test-");
        AtomicBoolean cleaned = new AtomicBoolean();
        try {
            Files.writeString(root.resolve("README.md"),
                    "# Demo\npassword=fake-secret\n````\n");
            RepositoryCloner cloner = new RepositoryCloner() {
                @Override
                public RepositoryCheckout cloneRepository(GitHubRepositoryUrl repository) {
                    return new RepositoryCheckout(root, root);
                }

                @Override
                public void cleanup(RepositoryCheckout checkout) {
                    cleaned.set(true);
                }
            };
            DocumentationService service = new DocumentationService(
                    repository -> new RepositoryMetadata("demo", "sample repository"),
                    cloner);
            ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
            ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();

            int exitCode = DocumentationCli.run(
                    new String[]{"https://github.com/example/demo"},
                    new PrintStream(outputBytes),
                    new PrintStream(errorBytes),
                    service);
            String report = outputBytes.toString(StandardCharsets.UTF_8);

            assertEquals(exitCode, 0);
            assertTrue(cleaned.get());
            assertTrue(report.contains("## Repository Name"));
            assertTrue(report.contains("## Description"));
            assertTrue(report.contains("## README"));
            assertTrue(report.contains("## Maven Dependencies"));
            assertTrue(report.contains("Not Found"));
            assertFalse(report.contains("fake-secret"));
            assertEquals(errorBytes.size(), 0);
        } finally {
            deleteTree(root);
        }
    }

    @Test
    public void invalidUrlDoesNotCallServiceOrEmitReport() {
        ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
        ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
        DocumentationService service = new DocumentationService(
                repository -> {
                    throw new AssertionError("Invalid input must not access the repository.");
                },
                new RepositoryCloner() {
                    @Override
                    public RepositoryCheckout cloneRepository(GitHubRepositoryUrl repository) {
                        throw new AssertionError("Invalid input must not clone.");
                    }

                    @Override
                    public void cleanup(RepositoryCheckout checkout) {
                    }
                });

        int exitCode = DocumentationCli.run(
                new String[]{"https://github.com/example/demo?tab=readme"},
                new PrintStream(outputBytes),
                new PrintStream(errorBytes),
                service);

        assertEquals(exitCode, 2);
        assertEquals(outputBytes.size(), 0);
        assertTrue(errorBytes.toString(StandardCharsets.UTF_8).contains("canonical format"));
    }

    @Test
    public void inaccessibleRepositoryEmitsOnlySanitizedError() {
        ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
        ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
        DocumentationService service = new DocumentationService(
                repository -> {
                    throw new RepositoryAccessException("unsafe secret must not escape");
                },
                new RepositoryCloner() {
                    @Override
                    public RepositoryCheckout cloneRepository(GitHubRepositoryUrl repository) {
                        throw new AssertionError("Clone must not occur after API failure.");
                    }

                    @Override
                    public void cleanup(RepositoryCheckout checkout) {
                    }
                });

        int exitCode = DocumentationCli.run(
                new String[]{"https://github.com/example/demo"},
                new PrintStream(outputBytes),
                new PrintStream(errorBytes),
                service);

        assertEquals(exitCode, 1);
        assertEquals(outputBytes.size(), 0);
        assertTrue(errorBytes.toString(StandardCharsets.UTF_8).contains("Unable to access or process"));
        assertFalse(errorBytes.toString(StandardCharsets.UTF_8).contains("unsafe secret"));
    }

    @Test
    public void outputFailureReturnsNonZeroStatus() throws Exception {
        Path root = Files.createTempDirectory("docsync-service-test-");
        try {
            DocumentationService service = new DocumentationService(
                    repository -> new RepositoryMetadata("demo", "description"),
                    new RepositoryCloner() {
                        @Override
                        public RepositoryCheckout cloneRepository(GitHubRepositoryUrl repository) {
                            return new RepositoryCheckout(root, root);
                        }

                        @Override
                        public void cleanup(RepositoryCheckout checkout) {
                        }
                    });
            ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
            PrintStream failingOutput = new PrintStream(new OutputStream() {
                @Override
                public void write(int value) throws IOException {
                    throw new IOException("output unavailable");
                }
            });

            int exitCode = DocumentationCli.run(
                    new String[]{"https://github.com/example/demo"},
                    failingOutput,
                    new PrintStream(errorBytes),
                    service);

            assertEquals(exitCode, 1);
            assertTrue(errorBytes.toString(StandardCharsets.UTF_8)
                    .contains("Unable to write the documentation report."));
        } finally {
            deleteTree(root);
        }
    }

    private static void deleteTree(Path root) throws IOException {
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.sorted((left, right) -> right.compareTo(left)).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }
}
