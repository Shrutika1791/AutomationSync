package com.capstone.docsync;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.DosFileAttributeView;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class GitRepositoryCloner implements RepositoryCloner {
    private static final Duration CLONE_TIMEOUT = Duration.ofSeconds(120);
    private static final int MAX_RETRIES = 2;
    private static final Pattern RETRY_AFTER_PATTERN =
            Pattern.compile("(?im)^retry-after:[ \\t]*([^\\r\\n]+)[ \\t]*$");

    private final ProcessLauncher processLauncher;
    private final Duration cloneTimeout;
    private final Sleeper sleeper;

    public GitRepositoryCloner() {
        this(ProcessBuilder::start, CLONE_TIMEOUT, duration -> Thread.sleep(duration.toMillis()));
    }

    GitRepositoryCloner(ProcessLauncher processLauncher, Duration cloneTimeout, Sleeper sleeper) {
        this.processLauncher = processLauncher;
        this.cloneTimeout = cloneTimeout;
        this.sleeper = sleeper;
    }

    @Override
    public RepositoryCheckout cloneRepository(GitHubRepositoryUrl repository)
            throws RepositoryAccessException, IOException, InterruptedException {
        for (int attempt = 0; ; attempt++) {
            Path workingDirectory = Files.createTempDirectory("docsync-");
            Path repositoryDirectory = workingDirectory.resolve("repository");
            Path outputFile = workingDirectory.resolve("git-output.txt");
            Path globalConfig = workingDirectory.resolve("git-global.config");
            Process process = null;
            try {
                Files.createFile(globalConfig);
                ProcessBuilder builder = new ProcessBuilder(
                        "git",
                        "-c",
                        "credential.helper=",
                        "-c",
                        "http.extraHeader=",
                        "clone",
                        "--quiet",
                        "--depth",
                        "1",
                        "--no-tags",
                        "https://github.com/" + repository.owner() + "/" + repository.repository(),
                        repositoryDirectory.toString())
                        .redirectErrorStream(true)
                        .redirectOutput(outputFile.toFile());
                builder.environment().keySet().removeIf(name -> name.startsWith("GIT_CONFIG_"));
                builder.environment().put("GIT_CONFIG_NOSYSTEM", "1");
                builder.environment().put("GIT_CONFIG_GLOBAL", globalConfig.toString());
                builder.environment().put("GIT_TERMINAL_PROMPT", "0");
                builder.environment().put("GIT_ASKPASS", "");
                builder.environment().put("SSH_ASKPASS", "");
                process = processLauncher.start(builder);

                if (!process.waitFor(cloneTimeout.toMillis(), TimeUnit.MILLISECONDS)) {
                    process.destroyForcibly();
                    process.waitFor();
                    if (attempt < MAX_RETRIES) {
                        cleanupDirectory(workingDirectory);
                        sleeper.sleep(backoff(attempt));
                        continue;
                    }
                    throw new RepositoryAccessException(
                            "Unable to access the public GitHub repository.");
                }

                if (process.exitValue() == 0) {
                    return new RepositoryCheckout(workingDirectory, repositoryDirectory);
                }

                String output = Files.exists(outputFile)
                        ? Files.readString(outputFile)
                        : "";
                if (isTransientOutput(output) && attempt < MAX_RETRIES) {
                    Duration delay = retryDelay(output, attempt);
                    cleanupDirectory(workingDirectory);
                    sleeper.sleep(delay);
                    continue;
                }
                throw new RepositoryAccessException(
                        "Unable to access the public GitHub repository.");
            } catch (IOException | InterruptedException | RepositoryAccessException exception) {
                if (process == null || !process.isAlive()) {
                    cleanupDirectory(workingDirectory);
                } else {
                    process.destroyForcibly();
                    cleanupDirectory(workingDirectory);
                }
                throw exception;
            }
        }
    }

    @Override
    public void cleanup(RepositoryCheckout checkout) throws IOException {
        cleanupDirectory(checkout.workingDirectory());
    }

    static boolean isTransientOutput(String output) {
        String normalized = output.toLowerCase(Locale.ROOT);
        return normalized.contains("429")
                || normalized.matches("(?s).*\\b5\\d\\d\\b.*")
                || normalized.contains("could not resolve")
                || normalized.contains("could not connect")
                || normalized.contains("failed to connect")
                || normalized.contains("connection timed out")
                || normalized.contains("connection reset")
                || normalized.contains("connection refused")
                || normalized.contains("network is unreachable")
                || normalized.contains("remote end hung up")
                || normalized.contains("operation timed out")
                || normalized.contains("tls connection")
                || normalized.contains("gnutls recv error")
                || normalized.contains("ssl_error_syscall");
    }

    static Duration retryDelay(String output, int attempt) {
        Matcher matcher = RETRY_AFTER_PATTERN.matcher(output);
        if (matcher.find()) {
            String value = matcher.group(1).trim();
            try {
                long seconds = Long.parseLong(value);
                return Duration.ofSeconds(Math.min(30, Math.max(0, seconds)));
            } catch (NumberFormatException ignored) {
                try {
                    Duration delay = Duration.between(
                            Instant.now(),
                            ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant());
                    return delay.isNegative() ? Duration.ZERO : bounded(delay);
                } catch (DateTimeParseException ignoredDate) {
                    return backoff(attempt);
                }
            }
        }
        return backoff(attempt);
    }

    private static Duration bounded(Duration delay) {
        Duration maximum = Duration.ofSeconds(30);
        return delay.compareTo(maximum) > 0 ? maximum : delay;
    }

    private static Duration backoff(int attempt) {
        return Duration.ofSeconds(1L << attempt);
    }

    private static void cleanupDirectory(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(directory)) {
            for (Path path : paths.sorted((left, right) -> right.compareTo(left)).toList()) {
                DosFileAttributeView dosAttributes =
                        Files.getFileAttributeView(path, DosFileAttributeView.class);
                if (dosAttributes != null) {
                    dosAttributes.setReadOnly(false);
                }
                Files.deleteIfExists(path);
            }
        }
    }

    @FunctionalInterface
    interface ProcessLauncher {
        Process start(ProcessBuilder builder) throws IOException;
    }

    @FunctionalInterface
    interface Sleeper {
        void sleep(Duration duration) throws InterruptedException;
    }
}
