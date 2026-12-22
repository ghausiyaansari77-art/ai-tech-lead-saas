
package com.techlead.ai_tech_lead;

import com.techlead.ai_tech_lead.compiler.DockerSandboxRunner;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DockerSandboxRunnerTest {

    private final DockerSandboxRunner runner =
            new DockerSandboxRunner();

    @Test
    void shouldDetectLinuxDockerEngine() throws Exception {
        String result = runner.checkDocker();

        assertEquals("linux", result);
    }

    @Test
    void shouldCompileAndExecuteJavaCodeInsideDocker()
            throws Exception {

        String sourceCode = """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("Sandbox Java OK");
                    }
                }
                """;

        String result = runner.runJava(sourceCode, "");

        assertTrue(
                result.contains("Sandbox Java OK"),
                "Expected Java output, but received: " + result
        );
    }

    @Test
    void shouldPassInputToJavaProgram() throws Exception {
        String sourceCode = """
                import java.util.Scanner;

                public class Main {
                    public static void main(String[] args) {
                        Scanner scanner = new Scanner(System.in);
                        System.out.println("Hello " + scanner.nextLine());
                    }
                }
                """;

        String result = runner.runJava(sourceCode, "World\n");

        assertTrue(
                result.contains("Hello World"),
                "Expected program to receive input, but received: "
                        + result
        );
    }

    @Test
    void shouldReportCompilationFailure() throws Exception {
        String sourceCode = """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("Missing semicolon")
                    }
                }
                """;

        String result = runner.runJava(sourceCode, "");

        assertTrue(
                result.startsWith("EXECUTION_FAILED:"),
                "Expected compilation failure, but received: " + result
        );
    }

    @Test
    void shouldStopInfiniteLoopWithinExecutionLimit()
            throws Exception {

        String sourceCode = """
                public class Main {
                    public static void main(String[] args) {
                        while (true) {
                        }
                    }
                }
                """;

        long start = System.nanoTime();

        String result = runner.runJava(sourceCode, "");

        long elapsedMs =
                (System.nanoTime() - start) / 1_000_000;

        assertTrue(
                result.startsWith("EXECUTION_TIMEOUT:")
                        || result.startsWith("EXECUTION_FAILED:"),
                "Expected timeout or terminated execution, but received: "
                        + result
        );

        assertTrue(
                elapsedMs < 25_000,
                "Execution took too long: " + elapsedMs + " ms"
        );
    }

    @Test
    void shouldRejectEmptySourceCode() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> runner.runJava(" ", "")
        );

        assertEquals(
                "Source code cannot be empty.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectSourceCodeLargerThan64Kb() {
        String sourceCode = " ".repeat(65 * 1024);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> runner.runJava(sourceCode, "")
        );

        assertEquals(
                "Source code exceeds the 64 KB limit.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectInputLargerThan16Kb() {
        String sourceCode = """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("OK");
                    }
                }
                """;

        String oversizedInput = "x".repeat(17 * 1024);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> runner.runJava(sourceCode, oversizedInput)
        );

        assertEquals(
                "Input exceeds the 16 KB limit.",
                exception.getMessage()
        );
    }
}

