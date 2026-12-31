package com.capstone.docsync;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

public final class ReadmeExtractor {
    private static final List<String> PREFERRED_NAMES =
            List.of("README.md", "README", "README.adoc", "README.rst");

    public Optional<String> extract(Path repositoryDirectory) throws IOException {
        Path repositoryRoot = repositoryDirectory.toRealPath();
        List<Path> rootFiles;
        try (Stream<Path> entries = Files.list(repositoryRoot)) {
            rootFiles = entries.filter(file -> Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
                    .sorted((left, right) -> left.getFileName().toString()
                            .compareToIgnoreCase(right.getFileName().toString()))
                    .toList();
        }

        for (String preferredName : PREFERRED_NAMES) {
            String target = preferredName.toLowerCase(Locale.ROOT);
            for (Path file : rootFiles) {
                if (file.getFileName().toString().toLowerCase(Locale.ROOT).equals(target)) {
                    Path resolvedFile = file.toRealPath();
                    if (resolvedFile.startsWith(repositoryRoot)) {
                        return Optional.of(Files.readString(resolvedFile, StandardCharsets.UTF_8));
                    }
                }
            }
        }
        return Optional.empty();
    }
}
