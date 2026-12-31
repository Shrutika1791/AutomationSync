package com.capstone.docsync;

import java.io.PrintStream;

public final class DocumentationCli {
    private DocumentationCli() {
    }

    public static void main(String[] args) {
        DocumentationService service = new DocumentationService(
                new GitHubApiClient(),
                new GitRepositoryCloner());
        int exitCode = run(args, System.out, System.err, service);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    static int run(
            String[] args,
            PrintStream output,
            PrintStream error,
            DocumentationService service) {
        if (args.length != 1) {
            error.println("Error: provide one public GitHub repository URL.");
            return 2;
        }

        GitHubRepositoryUrl repository;
        try {
            repository = GitHubRepositoryUrl.parse(args[0]);
        } catch (IllegalArgumentException exception) {
            error.println("Error: Repository URL must use the canonical format "
                    + "https://github.com/{owner}/{repo}");
            return 2;
        }

        RepositoryDocumentation documentation;
        try {
            documentation = service.generate(repository);
        } catch (RepositoryAccessException | java.io.IOException exception) {
            error.println("Error: Unable to access or process the public GitHub repository.");
            return 1;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            error.println("Error: Repository access was interrupted.");
            return 1;
        }

        output.print(new MarkdownReportRenderer().render(documentation));
        output.flush();
        if (output.checkError()) {
            error.println("Error: Unable to write the documentation report.");
            return 1;
        }
        return 0;
    }
}
