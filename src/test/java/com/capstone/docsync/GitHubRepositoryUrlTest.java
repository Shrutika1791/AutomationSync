package com.capstone.docsync;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.expectThrows;

public class GitHubRepositoryUrlTest {
    @Test
    public void parsesCanonicalRepositoryUrl() {
        GitHubRepositoryUrl result = GitHubRepositoryUrl.parse("https://github.com/octo-org/docs-sync");

        assertEquals(result.owner(), "octo-org");
        assertEquals(result.repository(), "docs-sync");
    }

    @Test
    public void preservesSupportedCharactersAndCaseInPathSegments() {
        GitHubRepositoryUrl result = GitHubRepositoryUrl.parse("https://github.com/Octo.Org/Docs_sync-v1.2");

        assertEquals(result.owner(), "Octo.Org");
        assertEquals(result.repository(), "Docs_sync-v1.2");
    }

    @Test(dataProvider = "nonCanonicalUrls")
    public void rejectsNonCanonicalRepositoryUrls(String input) {
        expectThrows(IllegalArgumentException.class, () -> GitHubRepositoryUrl.parse(input));
    }

    @DataProvider
    public Object[][] nonCanonicalUrls() {
        return new Object[][]{
                {null},
                {""},
                {"   "},
                {"http://github.com/owner/repo"},
                {"https://GITHUB.COM/owner/repo"},
                {"https://www.github.com/owner/repo"},
                {"https://github.com"},
                {"https://user@github.com/owner/repo"},
                {"https://github.com:443/owner/repo"},
                {"https://github.com/owner"},
                {"https://github.com/owner/repo/"},
                {"https://github.com/owner/repo/extra"},
                {"https://github.com/owner%2Frepo/project"},
                {"https://github.com/../repo"},
                {"https://github.com/owner/repo?tab=readme"},
                {"https://github.com/owner/repo#readme"},
                {"https://github.com/owner/repo#"}
        };
    }
}
