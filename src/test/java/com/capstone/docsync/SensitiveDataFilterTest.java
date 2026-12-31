package com.capstone.docsync;

import org.testng.annotations.Test;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

public class SensitiveDataFilterTest {
    @Test
    public void redactsCommonCredentialsBeforeRendering() {
        String source = """
                password="fake-password"
                authorization: Bearer fake-bearer-token
                GitHub token: ghp_abcdefghijklmnopqrstuvwxyz1234567890
                aws_secret_access_key=fake-aws-secret
                Clone: https://alice:fake-password@example.test/repo
                -----BEGIN PRIVATE KEY-----
                fake-private-key
                -----END PRIVATE KEY-----
                """;
        String filtered = new SensitiveDataFilter().filter(
                new RepositoryDocumentation("demo", null, source, null)).readme();

        assertFalse(filtered.contains("fake-password"));
        assertFalse(filtered.contains("fake-bearer-token"));
        assertFalse(filtered.contains("ghp_abcdefghijklmnopqrstuvwxyz1234567890"));
        assertFalse(filtered.contains("fake-aws-secret"));
        assertFalse(filtered.contains("alice:"));
        assertFalse(filtered.contains("fake-private-key"));
        assertTrue(filtered.contains("[REDACTED]"));
    }
}
