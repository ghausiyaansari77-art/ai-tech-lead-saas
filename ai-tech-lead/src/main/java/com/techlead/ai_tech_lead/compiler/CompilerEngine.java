
package com.techlead.ai_tech_lead.compiler;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

@Service
public class CompilerEngine {

    private static final int MAX_SOURCE_BYTES = 64 * 1024;
    private static final int MAX_INPUT_BYTES = 16 * 1024;

    private static final Set<String> SUPPORTED_LANGUAGES = Set.of(
            "java",
            "python",
            "javascript",
            "typescript",
            "c",
            "c++",
            "go",
            "kotlin",
            "c#",
            "php"
    );

    private final DockerSandboxRunner dockerSandboxRunner;

    public CompilerEngine(DockerSandboxRunner dockerSandboxRunner) {
        this.dockerSandboxRunner = dockerSandboxRunner;
    }

    /**
     * Backward-compatible Java execution method.
     */
    public ExecutionMetrics runJavaSandbox(
            String sourceCode,
            String inputData
    ) {
        return runSandbox("Java", sourceCode, inputData);
    }

    /**
     * Generic multi-language execution method.
     */
    public ExecutionMetrics runSandbox(
            String language,
            String sourceCode,
            String inputData
    ) {

        ExecutionMetrics metrics = new ExecutionMetrics();

        long startTime = System.nanoTime();

        try {

            validateLanguage(language);
            validateSource(sourceCode);

            String safeInput = inputData == null ? "" : inputData;

            if (safeInput.getBytes(StandardCharsets.UTF_8).length
                    > MAX_INPUT_BYTES) {

                throw new IllegalArgumentException(
                        "Input exceeds the 16 KB limit."
                );
            }

            SandboxExecutionResult result =
                    dockerSandboxRunner.runSandbox(
                            language,
                            sourceCode,
                            safeInput
                    );

            metrics.setSuccess(result.isSuccess());

            metrics.setRuntimeStatus(
                    result.status().name()
            );

            String output = result.output();

            if (result.status()
                    == SandboxExecutionResult.Status.PASSED
                    && (output == null || output.isBlank())) {

                output = "Code executed successfully with zero output.";
            }

            metrics.setConsoleLogs(output);

        } catch (IllegalArgumentException exception) {

            metrics.setSuccess(false);
            metrics.setRuntimeStatus("VALIDATION_FAILED");
            metrics.setConsoleLogs(exception.getMessage());

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            metrics.setSuccess(false);
            metrics.setRuntimeStatus("SYSTEM_FAULT");
            metrics.setConsoleLogs(
                    "Sandbox execution was interrupted."
            );

        } catch (Exception exception) {

            metrics.setSuccess(false);
            metrics.setRuntimeStatus("SYSTEM_FAULT");

            metrics.setConsoleLogs(
                    "Sandbox execution failed. Please check Docker availability and runtime configuration."
            );

        } finally {

            long duration =
                    System.nanoTime() - startTime;

            metrics.setExecutionDurationMs(
                    duration / 1_000_000.0
            );

            // Actual container memory usage is not currently measured.
            // Do not report the configured Docker memory limit as actual usage.
            metrics.setMemoryConsumptionMb(0.0);
        }

        return metrics;
    }

    private void validateLanguage(String language) {

        if (language == null || language.isBlank()) {
            throw new IllegalArgumentException(
                    "Programming language is required."
            );
        }

        String normalized = normalizeLanguage(language);

        if (!SUPPORTED_LANGUAGES.contains(normalized)) {
            throw new IllegalArgumentException(
                    "Unsupported programming language: " + language
            );
        }
    }

   private void validateSource(String sourceCode) {
    if (sourceCode == null) {
        throw new IllegalArgumentException("Source code cannot be empty.");
    }

    if (sourceCode.getBytes(StandardCharsets.UTF_8).length > MAX_SOURCE_BYTES) {
        throw new IllegalArgumentException("Source code exceeds the 64 KB limit.");
    }

    if (sourceCode.isBlank()) {
        throw new IllegalArgumentException("Source code cannot be empty.");
    }
}

    private String normalizeLanguage(String language) {

        String normalized =
                language.trim().toLowerCase(Locale.ROOT);

        return switch (normalized) {

            case "js" -> "javascript";

            case "ts" -> "typescript";

            case "py", "python3" -> "python";

            case "cpp", "c plus plus" -> "c++";

            case "csharp", "c sharp", "c-sharp" -> "c#";

            default -> normalized;
        };
    }
}
