
package com.techlead.ai_tech_lead.compiler;

import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Component
public class DockerSandboxRunner {

        private static final long PROCESS_TIMEOUT_SECONDS = 35;
       

        private static final int MAX_SOURCE_BYTES = 64 * 1024;
        private static final int MAX_INPUT_BYTES = 16 * 1024;
        private static final int MAX_OUTPUT_CHARS = 16 * 1024;

        private static final int EXIT_COMPILATION_FAILED = 20;
        private static final int EXIT_EXECUTION_TIMEOUT = 21;
        private static final int EXIT_RUNTIME_CRASH = 22;

        private record RuntimeConfig(
                        String image,
                        String fileName,
                        int memoryMb,
                        String command) {
        }

        private static final Map<String, RuntimeConfig> RUNTIMES = Map.ofEntries(

                        Map.entry("java", new RuntimeConfig(
                                        "eclipse-temurin:21-jdk",
                                        "Main.java",
                                        384,
                                        "cp /input/Main.java /work/Main.java && " +
                                                        "cd /work && " +
                                                        "if ! javac Main.java; then exit 20; fi; " +
                                                        "timeout 3s java Main; " +
                                                        "code=$?; " +
                                                        "if [ \"$code\" -eq 124 ]; then exit 21; fi; " +
                                                        "if [ \"$code\" -ne 0 ]; then exit 22; fi; exit 0")),

                        Map.entry("python", new RuntimeConfig(
                                        "python:3.12-slim",
                                        "main.py",
                                        256,
                                        "cp /input/main.py /work/main.py && " +
                                                        "cd /work && timeout 3s python main.py; " +
                                                        "code=$?; " +
                                                        "if [ \"$code\" -eq 124 ]; then exit 21; fi; " +
                                                        "if [ \"$code\" -ne 0 ]; then exit 22; fi; exit 0")),

                        Map.entry("javascript", new RuntimeConfig(
                                        "node:22-alpine",
                                        "main.js",
                                        256,
                                        "cp /input/main.js /work/main.js && " +
                                                        "cd /work && timeout 3s node main.js; " +
                                                        "code=$?; " +
                                                        "if [ \"$code\" -eq 124 ]; then exit 21; fi; " +
                                                        "if [ \"$code\" -ne 0 ]; then exit 22; fi; exit 0")),

                        Map.entry("typescript", new RuntimeConfig(
                                        "ai-tech-lead-typescript:1.0",
                                        "main.ts",
                                        256,
                                        "cp /input/main.ts /work/main.ts && " +
                                                        "cd /work && " +
                                                        "if ! tsc --target ES2022 --module commonjs " +
                                                        "main.ts --outDir out; then exit 20; fi; " +
                                                        "timeout 3s node out/main.js; " +
                                                        "code=$?; " +
                                                        "if [ \"$code\" -eq 124 ]; then exit 21; fi; " +
                                                        "if [ \"$code\" -ne 0 ]; then exit 22; fi; exit 0")),

                        Map.entry("c", new RuntimeConfig(
                                        "gcc:14",
                                        "main.c",
                                        384,
                                        "cp /input/main.c /work/main.c && " +
                                                        "cd /work && " +
                                                        "if ! gcc -O2 main.c -o main; then exit 20; fi; " +
                                                        "timeout 3s ./main; " +
                                                        "code=$?; " +
                                                        "if [ \"$code\" -eq 124 ]; then exit 21; fi; " +
                                                        "if [ \"$code\" -ne 0 ]; then exit 22; fi; exit 0")),

                        Map.entry("c++", new RuntimeConfig(
                                        "gcc:14",
                                        "main.cpp",
                                        384,
                                        "cp /input/main.cpp /work/main.cpp && " +
                                                        "cd /work && " +
                                                        "if ! g++ -O2 main.cpp -o main; then exit 20; fi; " +
                                                        "timeout 3s ./main; " +
                                                        "code=$?; " +
                                                        "if [ \"$code\" -eq 124 ]; then exit 21; fi; " +
                                                        "if [ \"$code\" -ne 0 ]; then exit 22; fi; exit 0")),

                        Map.entry("go", new RuntimeConfig(
                                        "golang:1.24-alpine",
                                        "main.go",
                                        384,
                                        "mkdir -p /tmp/go-cache && " +
                                                        "cp /input/main.go /work/main.go && " +
                                                        "cd /work && " +
                                                        "if ! go build -o main main.go; then exit 20; fi; " +
                                                        "timeout 3s ./main; " +
                                                        "code=$?; " +
                                                        "if [ \"$code\" -eq 124 ]; then exit 21; fi; " +
                                                        "if [ \"$code\" -ne 0 ]; then exit 22; fi; exit 0")),

                        Map.entry("kotlin", new RuntimeConfig(
                                        "zenika/kotlin:latest",
                                        "Main.kt",
                                        512,
                                        "cp /input/Main.kt /work/Main.kt && " +
                                                        "cd /work && " +
                                                        "if ! kotlinc Main.kt -include-runtime -d Main.jar; " +
                                                        "then exit 20; fi; " +
                                                        "timeout 3s java -jar Main.jar; " +
                                                        "code=$?; " +
                                                        "if [ \"$code\" -eq 124 ]; then exit 21; fi; " +
                                                        "if [ \"$code\" -ne 0 ]; then exit 22; fi; exit 0")),

                        Map.entry("c#", new RuntimeConfig(
                                        "mcr.microsoft.com/dotnet/sdk:8.0",
                                        "Program.cs",
                                        512,
                                        "mkdir -p /work/project /tmp/dotnet && " +
                                                        "cp /input/Program.cs /work/project/Program.cs && " +
                                                        "cd /work/project && " +
                                                        "printf '%s\\n' " +
                                                        "'<Project Sdk=\"Microsoft.NET.Sdk\"><PropertyGroup>" +
                                                        "<OutputType>Exe</OutputType>" +
                                                        "<TargetFramework>net8.0</TargetFramework>" +
                                                        "<ImplicitUsings>enable</ImplicitUsings>" +
                                                        "<Nullable>enable</Nullable>" +
                                                        "</PropertyGroup></Project>' > project.csproj && " +
                                                        "if ! dotnet restore project.csproj --ignore-failed-sources; " +
                                                        "then exit 20; fi; " +
                                                        "if ! dotnet build project.csproj --no-restore -o /work/out; " +
                                                        "then exit 20; fi; " +
                                                        "timeout 3s dotnet /work/out/project.dll; " +
                                                        "code=$?; " +
                                                        "if [ \"$code\" -eq 124 ]; then exit 21; fi; " +
                                                        "if [ \"$code\" -ne 0 ]; then exit 22; fi; exit 0")),

                        Map.entry("php", new RuntimeConfig(
                                        "php:8.4-cli-alpine",
                                        "main.php",
                                        256,
                                        "cp /input/main.php /work/main.php && " +
                                                        "cd /work && timeout 3s php main.php; " +
                                                        "code=$?; " +
                                                        "if [ \"$code\" -eq 124 ]; then exit 21; fi; " +
                                                        "if [ \"$code\" -ne 0 ]; then exit 22; fi; exit 0")));

        public String checkDocker() throws Exception {

                ProcessBuilder builder = new ProcessBuilder(
                                "docker", "info", "--format", "{{.OSType}}");

                builder.redirectErrorStream(true);

                Process process = builder.start();

                CompletableFuture<String> outputFuture = readOutputAsync(process);

                if (!process.waitFor(10, TimeUnit.SECONDS)) {
                        process.destroyForcibly();
                        throw new IllegalStateException("Docker check timed out.");
                }

                String output = getOutput(outputFuture);

                if (process.exitValue() != 0) {
                        throw new IllegalStateException("Docker check failed: " + output);
                }

                return output.trim();
        }

        // Backward-compatible method.
        public String runJava(
                        String sourceCode,
                        String inputData) throws IOException, InterruptedException {

                SandboxExecutionResult result = runJavaStructured(sourceCode, inputData);

                return formatLegacyResult(result);
        }

        // Backward-compatible Java structured method.
        public SandboxExecutionResult runJavaStructured(
                        String sourceCode,
                        String inputData) throws IOException, InterruptedException {

                return runSandbox("Java", sourceCode, inputData);
        }

        // Generic structured execution.
        public SandboxExecutionResult runStructured(
                        String language,
                        String sourceCode,
                        String inputData) throws IOException, InterruptedException {

                return runSandbox(language, sourceCode, inputData);
        }

        public SandboxExecutionResult runSandbox(
                        String language,
                        String sourceCode,
                        String inputData) throws IOException, InterruptedException {

                validateSource(sourceCode);

                String safeInput = inputData == null ? "" : inputData;

                if (safeInput.getBytes(StandardCharsets.UTF_8).length > MAX_INPUT_BYTES) {
                        throw new IllegalArgumentException(
                                        "Input exceeds the 16 KB limit.");
                }

                String normalizedLanguage = normalizeLanguage(language);

                RuntimeConfig config = RUNTIMES.get(normalizedLanguage);

                if (config == null) {
                        throw new IllegalArgumentException(
                                        "Unsupported programming language: " + language);
                }

                Path tempDir = Files.createTempDirectory("docker_sandbox_");

                String containerName = "ai-sandbox-" +
                                UUID.randomUUID().toString().replace("-", "");

                Process process = null;

                try {
                        Files.writeString(
                                        tempDir.resolve(config.fileName()),
                                        sourceCode,
                                        StandardCharsets.UTF_8);

                        String mountSource = tempDir.toAbsolutePath()
                                        .toString()
                                        .replace("\\", "/");

                        ProcessBuilder builder = new ProcessBuilder(
                                        "docker", "run",
                                        "--rm",
                                        "-i",
                                        "--name", containerName,
                                        "--network", "none",
                                        "--memory", config.memoryMb() + "m",
                                        "--memory-swap", config.memoryMb() + "m",
                                        "--cpus", "0.5",
                                        "--pids-limit", "64",
                                        "--read-only",
                                        "--tmpfs",
                                        "/work:rw,nosuid,nodev," +
                                                        (normalizedLanguage.equals("c") ||
                                                                        normalizedLanguage.equals("c++") ||
                                                                        normalizedLanguage.equals("go")
                                                                                        ? "exec"
                                                                                        : "noexec")
                                                        +
                                                        ",size=64m,uid=10001,gid=10001",
                                        "--tmpfs",
                                        "/tmp:rw,nosuid,nodev,noexec,size=128m,uid=10001,gid=10001",
                                        "--cap-drop", "ALL",
                                        "--security-opt", "no-new-privileges",
                                        "--user", "10001:10001",
                                        "-e", "HOME=/tmp",
                                        "-e", "DOTNET_CLI_HOME=/tmp",
                                        "-e", "DOTNET_CLI_TELEMETRY_OPTOUT=1",
                                        "-e", "DOTNET_NOLOGO=1",
                                        "-e", "NuGetAudit=false",
                                        "-e", "GOCACHE=/tmp/go-cache",
                                        "-v", mountSource + ":/input:ro",
                                        config.image(),
                                        "sh", "-c", config.command());

                        builder.redirectErrorStream(true);

                        process = builder.start();

                        CompletableFuture<String> outputFuture = readOutputAsync(process);

                        try (OutputStream stdin = process.getOutputStream()) {
                                if (!safeInput.isEmpty()) {
                                        stdin.write(safeInput.getBytes(StandardCharsets.UTF_8));
                                        stdin.flush();
                                }
                        }

                        boolean completed = process.waitFor(
                                        PROCESS_TIMEOUT_SECONDS,
                                        TimeUnit.SECONDS);

                        if (!completed) {
                                process.destroyForcibly();
                                process.waitFor(2, TimeUnit.SECONDS);
                                stopContainer(containerName);

                                return new SandboxExecutionResult(
                                                SandboxExecutionResult.Status.EXECUTION_TIMEOUT,
                                                "Docker execution exceeded " +
                                                                PROCESS_TIMEOUT_SECONDS + " seconds.",
                                                -1);
                        }

                        String output = getOutput(outputFuture);

                        int exitCode = process.exitValue();

                        if (exitCode == 0) {
                                return new SandboxExecutionResult(
                                                SandboxExecutionResult.Status.PASSED,
                                                output,
                                                0);
                        }

                        if (exitCode == EXIT_COMPILATION_FAILED) {
                                return new SandboxExecutionResult(
                                                SandboxExecutionResult.Status.COMPILATION_FAILED,
                                                output,
                                                exitCode);
                        }

                        if (exitCode == EXIT_EXECUTION_TIMEOUT
                                        || exitCode == 124) {
                                return new SandboxExecutionResult(
                                                SandboxExecutionResult.Status.EXECUTION_TIMEOUT,
                                                output,
                                                EXIT_EXECUTION_TIMEOUT);
                        }

                        if (exitCode == EXIT_RUNTIME_CRASH) {
                                return new SandboxExecutionResult(
                                                SandboxExecutionResult.Status.RUNTIME_CRASH,
                                                output,
                                                exitCode);
                        }

                        return new SandboxExecutionResult(
                                        SandboxExecutionResult.Status.SYSTEM_FAULT,
                                        "Docker execution failed with exit code " +
                                                        exitCode + ".\n" + output,
                                        exitCode);

                } finally {

                        if (process != null && process.isAlive()) {
                                process.destroyForcibly();
                        }

                        stopContainer(containerName);
                        deleteTemporaryDirectory(tempDir);
                }
        }

        private void validateSource(String sourceCode) {

                // First: Check null
                if (sourceCode == null) {
                        throw new IllegalArgumentException(
                                        "Source code cannot be empty.");
                }

                // Second: Check size BEFORE checking blank content
                if (sourceCode.getBytes(StandardCharsets.UTF_8).length > MAX_SOURCE_BYTES) {
                        throw new IllegalArgumentException(
                                        "Source code exceeds the 64 KB limit.");
                }

                // Third: Check empty or whitespace-only content
                if (sourceCode.isBlank()) {
                        throw new IllegalArgumentException(
                                        "Source code cannot be empty.");
                }
        }

        private String normalizeLanguage(String language) {

                if (language == null || language.isBlank()) {
                        throw new IllegalArgumentException("Language is required.");
                }

                String normalized = language.trim().toLowerCase(Locale.ROOT);

                return switch (normalized) {
                        case "js", "javascript" -> "javascript";
                        case "ts", "typescript" -> "typescript";
                        case "py", "python3" -> "python";
                        case "cpp", "c plus plus", "c++" -> "c++";
                        case "csharp", "c sharp", "c-sharp", "c#" -> "c#";
                        default -> normalized;
                };
        }

        private String formatLegacyResult(
                        SandboxExecutionResult result) {

                return switch (result.status()) {
                        case PASSED -> result.output().isBlank()
                                        ? "PASSED: Code executed successfully with zero output."
                                        : result.output();

                        case COMPILATION_FAILED, RUNTIME_CRASH ->
                                "EXECUTION_FAILED:\n" + result.output();

                        case EXECUTION_TIMEOUT ->
                                "EXECUTION_TIMEOUT: " + result.output();

                        case SYSTEM_FAULT ->
                                "SYSTEM_FAULT: " + result.output();
                        case NOT_EXECUTED ->
                                "NOT_EXECUTED: " + result.output();
                };
        }

        private CompletableFuture<String> readOutputAsync(
                        Process process) {

                return CompletableFuture.supplyAsync(() -> {
                        try {
                                return readLimited(
                                                process.getInputStream(),
                                                MAX_OUTPUT_CHARS);
                        } catch (IOException exception) {
                                throw new RuntimeException(
                                                "Failed to read process output.",
                                                exception);
                        }
                });
        }

        private String getOutput(
                        CompletableFuture<String> outputFuture) throws IOException, InterruptedException {

                try {
                        return outputFuture.get(3, TimeUnit.SECONDS);

                } catch (java.util.concurrent.TimeoutException exception) {
                        outputFuture.cancel(true);
                        throw new IOException(
                                        "Timed out while collecting process output.",
                                        exception);

                } catch (java.util.concurrent.ExecutionException exception) {
                        throw new IOException(
                                        "Failed to collect process output.",
                                        exception.getCause());
                }
        }

        private String readLimited(
                        InputStream inputStream,
                        int maxChars) throws IOException {

                StringBuilder output = new StringBuilder();
                boolean truncated = false;

                try (BufferedReader reader = new BufferedReader(
                                new InputStreamReader(
                                                inputStream,
                                                StandardCharsets.UTF_8))) {

                        char[] buffer = new char[1024];
                        int count;

                        while ((count = reader.read(buffer)) != -1) {

                                int remaining = maxChars - output.length();

                                if (remaining > 0) {
                                        int toAppend = Math.min(count, remaining);
                                        output.append(buffer, 0, toAppend);

                                        if (toAppend < count) {
                                                truncated = true;
                                        }
                                } else {
                                        truncated = true;
                                }
                        }
                }

                if (truncated) {
                        output.append("\n[Output truncated]");
                }

                return output.toString().trim();
        }

        private void stopContainer(String containerName) {

                try {
                        Process cleanup = new ProcessBuilder(
                                        "docker", "rm", "-f", containerName).redirectErrorStream(true).start();

                        if (!cleanup.waitFor(3, TimeUnit.SECONDS)) {
                                cleanup.destroyForcibly();
                        }

                } catch (Exception ignored) {
                        // Best-effort container cleanup.
                }
        }

        private void deleteTemporaryDirectory(Path tempDir) {

                try (var paths = Files.walk(tempDir)) {

                        paths.sorted(Comparator.reverseOrder())
                                        .forEach(path -> {
                                                try {
                                                        Files.deleteIfExists(path);
                                                } catch (IOException ignored) {
                                                        // Best-effort cleanup.
                                                }
                                        });

                } catch (IOException ignored) {
                        // Best-effort cleanup.
                }
        }
}
