package com.capstone.docsync;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.DefaultHandler;

public final class MavenDependencyExtractor {
    public Optional<List<MavenDependency>> extract(Path repositoryDirectory) {
        Path root;
        try {
            root = repositoryDirectory.toRealPath();
        } catch (IOException exception) {
            return Optional.empty();
        }
        Path rootPom = root.resolve("pom.xml");
        if (!Files.isRegularFile(rootPom, LinkOption.NOFOLLOW_LINKS)) {
            return Optional.empty();
        }

        Document rootDocument;
        try {
            rootDocument = parse(rootPom);
        } catch (IOException | SAXException | ParserConfigurationException exception) {
            return Optional.empty();
        }

        List<MavenDependency> dependencies = new ArrayList<>();
        Set<Path> visited = new HashSet<>();
        collectPom(root, rootPom, rootDocument, visited, dependencies);
        return dependencies.isEmpty() ? Optional.empty() : Optional.of(List.copyOf(dependencies));
    }

    private static void collectPom(
            Path repositoryRoot,
            Path pomPath,
            Document document,
            Set<Path> visited,
            List<MavenDependency> dependencies) {
        Path normalizedPom = pomPath.toAbsolutePath().normalize();
        if (!normalizedPom.startsWith(repositoryRoot) || !visited.add(normalizedPom)) {
            return;
        }

        Element project = document.getDocumentElement();
        collectDependencies(
                firstChild(project, "dependencies"),
                repositoryRoot.relativize(normalizedPom).toString().replace('\\', '/'),
                false,
                dependencies);

        Element dependencyManagement = firstChild(project, "dependencyManagement");
        if (dependencyManagement != null) {
            collectDependencies(
                    firstChild(dependencyManagement, "dependencies"),
                    repositoryRoot.relativize(normalizedPom).toString().replace('\\', '/'),
                    true,
                    dependencies);
        }

        Element profiles = firstChild(project, "profiles");
        if (profiles != null) {
            for (Element profile : children(profiles, "profile")) {
                collectDependencies(
                        firstChild(profile, "dependencies"),
                        repositoryRoot.relativize(normalizedPom).toString().replace('\\', '/'),
                        false,
                        dependencies);
                Element profileManagement = firstChild(profile, "dependencyManagement");
                if (profileManagement != null) {
                    collectDependencies(
                            firstChild(profileManagement, "dependencies"),
                            repositoryRoot.relativize(normalizedPom).toString().replace('\\', '/'),
                            true,
                            dependencies);
                }
            }
        }

        Element modules = firstChild(project, "modules");
        if (modules == null) {
            return;
        }

        for (Element module : children(modules, "module")) {
            String value = module.getTextContent().trim();
            if (value.isEmpty()) {
                continue;
            }
            Path modulePom = normalizedPom.getParent().resolve(value).normalize().resolve("pom.xml");
            if (!modulePom.toAbsolutePath().normalize().startsWith(repositoryRoot)
                    || !Files.isRegularFile(modulePom, LinkOption.NOFOLLOW_LINKS)) {
                continue;
            }
            try {
                Path resolvedModulePom = modulePom.toRealPath();
                if (resolvedModulePom.startsWith(repositoryRoot)) {
                    collectPom(
                            repositoryRoot,
                            resolvedModulePom,
                            parse(resolvedModulePom),
                            visited,
                            dependencies);
                }
            } catch (IOException | SAXException | ParserConfigurationException ignored) {
                // A malformed module POM does not discard dependencies from valid POMs.
            }
        }
    }

    private static void collectDependencies(
            Element dependencyList,
            String pomPath,
            boolean managed,
            List<MavenDependency> dependencies) {
        if (dependencyList == null) {
            return;
        }

        for (Element dependency : children(dependencyList, "dependency")) {
            dependencies.add(new MavenDependency(
                    pomPath,
                    text(dependency, "groupId"),
                    text(dependency, "artifactId"),
                    text(dependency, "version"),
                    text(dependency, "scope"),
                    managed));
        }
    }

    private static String text(Element parent, String name) {
        Element child = firstChild(parent, name);
        if (child == null) {
            return null;
        }
        String value = child.getTextContent().trim();
        return value.isEmpty() ? null : value;
    }

    private static Element firstChild(Element parent, String name) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && name.equals(localName(element))) {
                return element;
            }
        }
        return null;
    }

    private static List<Element> children(Element parent, String name) {
        List<Element> matches = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && name.equals(localName(element))) {
                matches.add(element);
            }
        }
        return matches;
    }

    private static String localName(Element element) {
        return element.getLocalName() == null ? element.getTagName() : element.getLocalName();
    }

    private static Document parse(Path pomPath)
            throws IOException, SAXException, ParserConfigurationException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var builder = factory.newDocumentBuilder();
        builder.setErrorHandler(new DefaultHandler() {
            @Override
            public void error(SAXParseException exception) throws SAXException {
                throw exception;
            }

            @Override
            public void fatalError(SAXParseException exception) throws SAXException {
                throw exception;
            }
        });
        Document document = builder.parse(pomPath.toFile());
        document.setDocumentURI(pomPath.toUri().toString());
        return document;
    }
}
