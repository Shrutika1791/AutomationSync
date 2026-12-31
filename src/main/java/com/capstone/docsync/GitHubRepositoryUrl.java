package com.capstone.docsync;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Pattern;

public record GitHubRepositoryUrl(String owner, String repository) {
    private static final Pattern PATH_SEGMENT = Pattern.compile("[A-Za-z0-9._-]+");
    private static final String INVALID_URL_MESSAGE =
            "Repository URL must use the canonical format https://github.com/{owner}/{repo}";

    public GitHubRepositoryUrl {
        if (!isValidPathSegment(owner) || !isValidPathSegment(repository)) {
            throw new IllegalArgumentException(INVALID_URL_MESSAGE);
        }
    }

    public static GitHubRepositoryUrl parse(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException(INVALID_URL_MESSAGE);
        }

        URI uri;
        try {
            uri = new URI(input);
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException(INVALID_URL_MESSAGE);
        }

        if (!"https".equals(uri.getScheme())
                || !"github.com".equals(uri.getHost())
                || uri.getRawUserInfo() != null
                || uri.getPort() != -1
                || uri.getRawQuery() != null
                || uri.getRawFragment() != null) {
            throw new IllegalArgumentException(INVALID_URL_MESSAGE);
        }

        String path = uri.getRawPath();
        if (path == null) {
            throw new IllegalArgumentException(INVALID_URL_MESSAGE);
        }

        String[] segments = path.split("/", -1);
        if (segments.length != 3 || !segments[0].isEmpty()) {
            throw new IllegalArgumentException(INVALID_URL_MESSAGE);
        }

        return new GitHubRepositoryUrl(segments[1], segments[2]);
    }

    private static boolean isValidPathSegment(String segment) {
        return segment != null
                && !segment.equals(".")
                && !segment.equals("..")
                && PATH_SEGMENT.matcher(segment).matches();
    }
}
