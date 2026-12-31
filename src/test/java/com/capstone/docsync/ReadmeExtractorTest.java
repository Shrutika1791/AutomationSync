package com.capstone.docsync;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Stream;
import org.testng.SkipException;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;

public class ReadmeExtractorTest {
    @Test
    public void prefersRootReadmeMarkdownCaseInsensitively() throws IOException {
        Path root = Files.createTempDirectory("docsync-readme-test-");
        try {
            Files.writeString(root.resolve("README.rst"), "rst");
            Files.writeString(root.resolve("readme.MD"), "markdown");
            Files.createDirectories(root.resolve("nested"));
            Files.writeString(root.resolve("nested").resolve("README.md"), "nested");

            assertEquals(new ReadmeExtractor().extract(root), Optional.of("markdown"));
        } finally {
            deleteTree(root);
        }
    }

    @Test
    public void returnsEmptyWhenNoSupportedRootReadmeExists() throws IOException {
        Path root = Files.createTempDirectory("docsync-readme-test-");
        try {
            Files.writeString(root.resolve("notes.txt"), "not a readme");

            assertFalse(new ReadmeExtractor().extract(root).isPresent());
        } finally {
            deleteTree(root);
        }
    }

    @Test
    public void doesNotReadRootReadmeSymlinkOutsideCheckout() throws IOException {
        Path parent = Files.createTempDirectory("docsync-readme-symlink-test-");
        Path root = parent.resolve("repository");
        try {
            Files.createDirectory(root);
            Path externalFile = parent.resolve("external-readme.md");
            Files.writeString(externalFile, "outside checkout");
            createSymlinkOrSkip(root.resolve("README.md"), externalFile);

            assertFalse(new ReadmeExtractor().extract(root).isPresent());
        } finally {
            deleteTree(parent);
        }
    }

    private static void createSymlinkOrSkip(Path link, Path target) {
        try {
            Files.createSymbolicLink(link, target);
        } catch (IOException | UnsupportedOperationException | SecurityException exception) {
            throw new SkipException("Symbolic links are unavailable in this test environment.");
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
