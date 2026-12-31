package com.capstone.docsync;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.testng.SkipException;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

public class MavenDependencyExtractorTest {
    @Test
    public void extractsRootAndModuleDependenciesIncludingManagedEntries() throws IOException {
        Path root = Files.createTempDirectory("docsync-maven-test-");
        try {
            Files.createDirectories(root.resolve("module-a"));
            Files.writeString(root.resolve("pom.xml"), """
                    <project xmlns="http://maven.apache.org/POM/4.0.0">
                      <modelVersion>4.0.0</modelVersion>
                      <modules><module>module-a</module></modules>
                      <dependencies>
                        <dependency><groupId>org.example</groupId><artifactId>runtime</artifactId>
                          <version>1.2</version><scope>runtime</scope></dependency>
                      </dependencies>
                      <dependencyManagement><dependencies>
                        <dependency><groupId>org.example</groupId><artifactId>managed</artifactId>
                          <version>2.0</version></dependency>
                      </dependencies></dependencyManagement>
                    </project>
                    """);
            Files.writeString(root.resolve("module-a").resolve("pom.xml"), """
                    <project xmlns="http://maven.apache.org/POM/4.0.0">
                      <modelVersion>4.0.0</modelVersion>
                      <artifactId>module-a</artifactId>
                      <dependencies>
                        <dependency><groupId>org.example</groupId><artifactId>module-dep</artifactId>
                          <version>3.0</version><scope>test</scope></dependency>
                      </dependencies>
                    </project>
                    """);

            List<MavenDependency> dependencies =
                    new MavenDependencyExtractor().extract(root).orElseThrow();

            assertEquals(dependencies.size(), 3);
            assertTrue(dependencies.stream().anyMatch(
                    dependency -> dependency.dependencyManagement()
                            && dependency.artifactId().equals("managed")));
            assertTrue(dependencies.stream().anyMatch(
                    dependency -> dependency.pomPath().equals("module-a/pom.xml")
                            && dependency.artifactId().equals("module-dep")));
            assertEquals(dependencies.get(0).scope(), "runtime");
        } finally {
            deleteTree(root);
        }
    }

    @Test
    public void returnsEmptyForMissingOrMalformedRootPom() throws IOException {
        Path root = Files.createTempDirectory("docsync-maven-test-");
        try {
            MavenDependencyExtractor extractor = new MavenDependencyExtractor();
            assertFalse(extractor.extract(root).isPresent());

            Files.writeString(root.resolve("pom.xml"), "<project><broken>");
            assertFalse(extractor.extract(root).isPresent());
        } finally {
            deleteTree(root);
        }
    }

    @Test
    public void ignoresModulePathsOutsideRepository() throws IOException {
        Path root = Files.createTempDirectory("docsync-maven-test-");
        try {
            Files.writeString(root.resolve("pom.xml"), """
                    <project><modules><module>../outside</module></modules></project>
                    """);
            assertFalse(new MavenDependencyExtractor().extract(root).isPresent());
        } finally {
            deleteTree(root);
        }
    }

    @Test
    public void rejectsExternalEntityDeclarations() throws IOException {
        Path root = Files.createTempDirectory("docsync-maven-test-");
        Path secret = root.resolve("sensitive.txt");
        try {
            Files.writeString(secret, "must-not-be-read");
            Files.writeString(root.resolve("pom.xml"), """
                    <!DOCTYPE project [
                      <!ENTITY external SYSTEM "%s">
                    ]>
                    <project><dependencies><dependency>
                      <groupId>org.example</groupId><artifactId>&external;</artifactId>
                    </dependency></dependencies></project>
                    """.formatted(secret.toUri()));

            assertFalse(new MavenDependencyExtractor().extract(root).isPresent());
        } finally {
            deleteTree(root);
        }
    }

    @Test
    public void extractsProfileDependenciesAndManagedDependencies() throws IOException {
        Path root = Files.createTempDirectory("docsync-maven-test-");
        try {
            Files.writeString(root.resolve("pom.xml"), """
                    <project>
                      <profiles><profile>
                        <dependencies><dependency>
                          <groupId>org.example</groupId><artifactId>profile-dep</artifactId>
                          <version>1.0</version>
                        </dependency></dependencies>
                        <dependencyManagement><dependencies><dependency>
                          <groupId>org.example</groupId><artifactId>profile-managed</artifactId>
                          <version>2.0</version>
                        </dependency></dependencies></dependencyManagement>
                      </profile></profiles>
                    </project>
                    """);

            List<MavenDependency> dependencies =
                    new MavenDependencyExtractor().extract(root).orElseThrow();

            assertEquals(dependencies.size(), 2);
            assertTrue(dependencies.stream().anyMatch(
                    dependency -> dependency.artifactId().equals("profile-dep")
                            && !dependency.dependencyManagement()));
            assertTrue(dependencies.stream().anyMatch(
                    dependency -> dependency.artifactId().equals("profile-managed")
                            && dependency.dependencyManagement()));
        } finally {
            deleteTree(root);
        }
    }

    @Test
    public void rejectsRootPomSymlinkOutsideCheckout() throws IOException {
        Path parent = Files.createTempDirectory("docsync-maven-symlink-test-");
        Path root = parent.resolve("repository");
        try {
            Files.createDirectory(root);
            Path externalPom = parent.resolve("external-pom.xml");
            Files.writeString(externalPom, """
                    <project><dependencies><dependency>
                      <groupId>org.example</groupId><artifactId>outside</artifactId><version>1</version>
                    </dependency></dependencies></project>
                    """);
            createSymlinkOrSkip(root.resolve("pom.xml"), externalPom);

            assertFalse(new MavenDependencyExtractor().extract(root).isPresent());
        } finally {
            deleteTree(parent);
        }
    }

    @Test
    public void rejectsModuleDirectorySymlinkOutsideCheckout() throws IOException {
        Path parent = Files.createTempDirectory("docsync-maven-symlink-test-");
        Path root = parent.resolve("repository");
        Path externalModule = parent.resolve("external-module");
        try {
            Files.createDirectory(root);
            Files.createDirectory(externalModule);
            Files.writeString(root.resolve("pom.xml"), """
                    <project><modules><module>module-a</module></modules></project>
                    """);
            Files.writeString(externalModule.resolve("pom.xml"), """
                    <project><dependencies><dependency>
                      <groupId>org.example</groupId><artifactId>outside</artifactId><version>1</version>
                    </dependency></dependencies></project>
                    """);
            createSymlinkOrSkip(root.resolve("module-a"), externalModule);

            assertFalse(new MavenDependencyExtractor().extract(root).isPresent());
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
