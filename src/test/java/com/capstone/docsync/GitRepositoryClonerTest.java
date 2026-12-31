package com.capstone.docsync;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.DosFileAttributeView;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.testng.annotations.Test;
import org.testng.SkipException;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

public class GitRepositoryClonerTest {
    @Test
    public void classifiesTransientAndPermanentCloneFailures() {
        assertTrue(GitRepositoryCloner.isTransientOutput("fatal: Could not resolve host"));
        assertTrue(GitRepositoryCloner.isTransientOutput("fatal: TLS connection was reset"));
        assertTrue(GitRepositoryCloner.isTransientOutput("The requested URL returned error: 503"));
        assertFalse(GitRepositoryCloner.isTransientOutput("repository not found"));
    }

    @Test
    public void honorsNumericRetryAfterWithinBound() {
        assertEquals(
                GitRepositoryCloner.retryDelay("Retry-After: 12", 0),
                Duration.ofSeconds(12));
        assertEquals(
                GitRepositoryCloner.retryDelay("Retry-After: 90", 0),
                Duration.ofSeconds(30));
    }

    @Test
    public void honorsHttpDateRetryAfterWithinBound() {
        String retryAfter = ZonedDateTime.now()
                .plusMinutes(10)
                .format(DateTimeFormatter.RFC_1123_DATE_TIME);

        assertEquals(
                GitRepositoryCloner.retryDelay("Retry-After: " + retryAfter, 0),
                Duration.ofSeconds(30));
    }

    @Test
    public void retriesTransientCloneFailureThenReturnsCheckout() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        List<Duration> delays = new ArrayList<>();
        GitRepositoryCloner cloner = new GitRepositoryCloner(
                builder -> {
                    if (calls.incrementAndGet() == 1) {
                        writeOutput(builder, "fatal: Could not resolve host\nRetry-After: 0\n");
                        return new FakeProcess(true, 1);
                    }
                    return new FakeProcess(true, 0);
                },
                Duration.ofSeconds(5),
                delays::add);

        RepositoryCheckout checkout =
                cloner.cloneRepository(GitHubRepositoryUrl.parse("https://github.com/example/sample"));

        assertEquals(calls.get(), 2);
        assertEquals(delays, List.of(Duration.ZERO));
        assertTrue(Files.isDirectory(checkout.repositoryDirectory().getParent()));
        cloner.cleanup(checkout);
        assertFalse(Files.exists(checkout.workingDirectory()));
    }

    @Test
    public void retriesTimeoutTwiceThenFailsAndCleansTemporaryDirectories() {
        AtomicInteger calls = new AtomicInteger();
        List<Duration> delays = new ArrayList<>();
        List<Path> workDirectories = new ArrayList<>();
        GitRepositoryCloner cloner = new GitRepositoryCloner(
                builder -> {
                    calls.incrementAndGet();
                    workDirectories.add(builder.redirectOutput().file().toPath().getParent());
                    return new FakeProcess(false, -1);
                },
                Duration.ofMinutes(2),
                delays::add);

        org.testng.Assert.expectThrows(
                RepositoryAccessException.class,
                () -> cloner.cloneRepository(
                        GitHubRepositoryUrl.parse("https://github.com/example/sample")));

        assertEquals(calls.get(), 3);
        assertEquals(delays, List.of(Duration.ofSeconds(1), Duration.ofSeconds(2)));
        assertTrue(workDirectories.stream().noneMatch(Files::exists));
    }

    @Test
    public void doesNotRetryPermanentCloneFailure() {
        AtomicInteger calls = new AtomicInteger();
        GitRepositoryCloner cloner = new GitRepositoryCloner(
                builder -> {
                    calls.incrementAndGet();
                    writeOutput(builder, "fatal: repository not found");
                    return new FakeProcess(true, 1);
                },
                Duration.ofSeconds(5),
                duration -> {
                });

        org.testng.Assert.expectThrows(
                RepositoryAccessException.class,
                () -> cloner.cloneRepository(
                        GitHubRepositoryUrl.parse("https://github.com/example/sample")));

        assertEquals(calls.get(), 1);
    }

    @Test
    public void cleanupDeletesReadOnlyCheckoutFiles() throws Exception {
        Path workingDirectory = Files.createTempDirectory("docsync-readonly-");
        Path repositoryDirectory = workingDirectory.resolve("repository");
        Files.createDirectories(repositoryDirectory.resolve(".git").resolve("objects").resolve("pack"));
        Path readOnlyFile = repositoryDirectory.resolve(".git").resolve("objects")
                .resolve("pack").resolve("pack-readonly.rev");
        Files.writeString(readOnlyFile, "read-only");
        DosFileAttributeView attributes =
                Files.getFileAttributeView(readOnlyFile, DosFileAttributeView.class);
        if (attributes == null) {
            throw new SkipException("DOS file attributes are unavailable.");
        }
        attributes.setReadOnly(true);

        new GitRepositoryCloner().cleanup(
                new RepositoryCheckout(workingDirectory, repositoryDirectory));

        assertFalse(Files.exists(workingDirectory));
    }

    private static void writeOutput(ProcessBuilder builder, String output) throws IOException {
        Files.writeString(builder.redirectOutput().file().toPath(), output);
    }

    private static final class FakeProcess extends Process {
        private final boolean completesWithinTimeout;
        private final int result;
        private boolean alive = true;

        private FakeProcess(boolean completesWithinTimeout, int result) {
            this.completesWithinTimeout = completesWithinTimeout;
            this.result = result;
        }

        @Override
        public OutputStream getOutputStream() {
            return new ByteArrayOutputStream();
        }

        @Override
        public InputStream getInputStream() {
            return new ByteArrayInputStream(new byte[0]);
        }

        @Override
        public InputStream getErrorStream() {
            return new ByteArrayInputStream(new byte[0]);
        }

        @Override
        public int waitFor() {
            alive = false;
            return result;
        }

        @Override
        public boolean waitFor(long timeout, TimeUnit unit) {
            if (completesWithinTimeout) {
                alive = false;
                return true;
            }
            return false;
        }

        @Override
        public int exitValue() {
            if (alive) {
                throw new IllegalThreadStateException();
            }
            return result;
        }

        @Override
        public void destroy() {
            alive = false;
        }

        @Override
        public Process destroyForcibly() {
            alive = false;
            return this;
        }

        @Override
        public boolean isAlive() {
            return alive;
        }
    }
}
