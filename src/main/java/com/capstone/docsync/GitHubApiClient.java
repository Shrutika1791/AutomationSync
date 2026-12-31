package com.capstone.docsync;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public final class GitHubApiClient implements RepositoryMetadataClient {
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(120);
    private static final Duration MAX_RETRY_DELAY = Duration.ofSeconds(30);
    private static final int MAX_RETRIES = 2;

    private final HttpTransport transport;
    private final Sleeper sleeper;

    public GitHubApiClient() {
        this(HttpTransport.create(HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build()), duration -> Thread.sleep(duration.toMillis()));
    }

    GitHubApiClient(HttpTransport transport, Sleeper sleeper) {
        this.transport = transport;
        this.sleeper = sleeper;
    }

    @Override
    public RepositoryMetadata fetch(GitHubRepositoryUrl repository)
            throws RepositoryAccessException, IOException, InterruptedException {
        URI uri = URI.create("https://api.github.com/repos/"
                + repository.owner() + "/" + repository.repository());

        for (int attempt = 0; ; attempt++) {
            ApiResponse response;
            try {
                response = transport.get(uri, REQUEST_TIMEOUT);
            } catch (IOException exception) {
                if (attempt < MAX_RETRIES) {
                    sleeper.sleep(backoff(attempt));
                    continue;
                }
                throw new RepositoryAccessException(
                        "Unable to access the public GitHub repository.", exception);
            }

            if (response.statusCode() == 200) {
                try {
                    return parseMetadata(response.body());
                } catch (IllegalArgumentException exception) {
                    throw new RepositoryAccessException(
                            "GitHub returned invalid repository metadata.", exception);
                }
            }

            if (isTransient(response.statusCode()) && attempt < MAX_RETRIES) {
                sleeper.sleep(retryDelay(response, attempt));
                continue;
            }

            throw new RepositoryAccessException("Unable to access the public GitHub repository.");
        }
    }

    static RepositoryMetadata parseMetadata(String json) {
        return new MetadataJsonReader(json).read();
    }

    private static final class MetadataJsonReader {
        private final String json;
        private int index;

        private MetadataJsonReader(String json) {
            this.json = json;
        }

        private RepositoryMetadata read() {
            if (json == null) {
                throw new IllegalArgumentException("Invalid JSON object.");
            }
            skipWhitespace();
            expect('{');
            String name = null;
            String description = null;
            skipWhitespace();
            while (!takeIf('}')) {
                String key = readString();
                skipWhitespace();
                expect(':');
                skipWhitespace();
                if ("name".equals(key)) {
                    name = readStringOrNull();
                } else if ("description".equals(key)) {
                    description = readStringOrNull();
                } else {
                    skipValue();
                }
                skipWhitespace();
                if (takeIf('}')) {
                    break;
                }
                expect(',');
                skipWhitespace();
            }
            skipWhitespace();
            if (index != json.length()) {
                throw new IllegalArgumentException("Invalid JSON object.");
            }
            return new RepositoryMetadata(name, description);
        }

        private String readStringOrNull() {
            if (takeIf('"')) {
                index--;
                return readString();
            }
            if (json.startsWith("null", index)) {
                index += 4;
                return null;
            }
            throw new IllegalArgumentException("Invalid metadata field.");
        }

        private String readString() {
            expect('"');
            StringBuilder decoded = new StringBuilder();
            while (index < json.length()) {
                char current = json.charAt(index++);
                if (current == '"') {
                    return decoded.toString();
                }
                if (current < 0x20) {
                    throw new IllegalArgumentException("Invalid JSON string.");
                }
                if (current != '\\') {
                    decoded.append(current);
                    continue;
                }
                if (index >= json.length()) {
                    throw new IllegalArgumentException("Invalid JSON escape.");
                }
                char escaped = json.charAt(index++);
                switch (escaped) {
                    case '"', '\\', '/' -> decoded.append(escaped);
                    case 'b' -> decoded.append('\b');
                    case 'f' -> decoded.append('\f');
                    case 'n' -> decoded.append('\n');
                    case 'r' -> decoded.append('\r');
                    case 't' -> decoded.append('\t');
                    case 'u' -> {
                        if (index + 4 > json.length()) {
                            throw new IllegalArgumentException("Invalid JSON escape.");
                        }
                        decoded.append((char) Integer.parseInt(json.substring(index, index + 4), 16));
                        index += 4;
                    }
                    default -> throw new IllegalArgumentException("Invalid JSON escape.");
                }
            }
            throw new IllegalArgumentException("Unterminated JSON string.");
        }

        private void skipValue() {
            if (index >= json.length()) {
                throw new IllegalArgumentException("Invalid JSON value.");
            }
            char first = json.charAt(index);
            if (first == '"') {
                readString();
                return;
            }
            if (first == '{' || first == '[') {
                char closing = first == '{' ? '}' : ']';
                int depth = 0;
                while (index < json.length()) {
                    char current = json.charAt(index++);
                    if (current == '"') {
                        index--;
                        readString();
                    } else if (current == first) {
                        depth++;
                    } else if (current == closing && --depth == 0) {
                        return;
                    }
                }
                throw new IllegalArgumentException("Unterminated JSON value.");
            }
            int start = index;
            while (index < json.length()
                    && json.charAt(index) != ','
                    && json.charAt(index) != '}'
                    && !Character.isWhitespace(json.charAt(index))) {
                index++;
            }
            if (start == index) {
                throw new IllegalArgumentException("Invalid JSON value.");
            }
        }

        private void skipWhitespace() {
            while (index < json.length() && Character.isWhitespace(json.charAt(index))) {
                index++;
            }
        }

        private boolean takeIf(char expected) {
            if (index < json.length() && json.charAt(index) == expected) {
                index++;
                return true;
            }
            return false;
        }

        private void expect(char expected) {
            if (!takeIf(expected)) {
                throw new IllegalArgumentException("Invalid JSON object.");
            }
        }
    }

    private Duration retryDelay(ApiResponse response, int attempt) {
        String retryAfter = response.firstHeader("Retry-After");
        if (retryAfter != null) {
            try {
                long seconds = Long.parseLong(retryAfter.trim());
                return bounded(Duration.ofSeconds(Math.max(0, seconds)));
            } catch (NumberFormatException ignored) {
                try {
                    Duration delay = Duration.between(
                            ZonedDateTime.now(),
                            ZonedDateTime.parse(retryAfter, DateTimeFormatter.RFC_1123_DATE_TIME));
                    return bounded(delay.isNegative() ? Duration.ZERO : delay);
                } catch (RuntimeException ignoredDate) {
                    return backoff(attempt);
                }
            }
        }
        return backoff(attempt);
    }

    private static Duration bounded(Duration duration) {
        return duration.compareTo(MAX_RETRY_DELAY) > 0 ? MAX_RETRY_DELAY : duration;
    }

    private static Duration backoff(int attempt) {
        return Duration.ofSeconds(Math.min(1L << attempt, MAX_RETRY_DELAY.toSeconds()));
    }

    private static boolean isTransient(int statusCode) {
        return statusCode == 429 || statusCode >= 500 && statusCode <= 599;
    }

    @FunctionalInterface
    interface Sleeper {
        void sleep(Duration duration) throws InterruptedException;
    }

    @FunctionalInterface
    interface HttpTransport {
        ApiResponse get(URI uri, Duration timeout) throws IOException, InterruptedException;

        static HttpTransport create(HttpClient client) {
            return (uri, timeout) -> {
                HttpRequest request = HttpRequest.newBuilder(uri)
                        .timeout(timeout)
                        .header("Accept", "application/vnd.github+json")
                        .header("X-GitHub-Api-Version", "2022-11-28")
                        .header("User-Agent", "Automated-Documentation-Sync")
                        .GET()
                        .build();
                HttpResponse<String> response = client.send(
                        request, HttpResponse.BodyHandlers.ofString());
                return new ApiResponse(response.statusCode(), response.body(), response.headers().map());
            };
        }
    }

    record ApiResponse(int statusCode, String body, Map<String, List<String>> headers) {
        String firstHeader(String name) {
            return headers.entrySet().stream()
                    .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                    .flatMap(entry -> entry.getValue().stream())
                    .findFirst()
                    .orElse(null);
        }
    }
}
