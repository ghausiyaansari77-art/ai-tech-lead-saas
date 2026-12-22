package com.techlead.ai_tech_lead.compiler;

public record SandboxExecutionResult(
        Status status,
        String output,
        int exitCode) {

    public enum Status {
        PASSED,
        COMPILATION_FAILED,
        EXECUTION_TIMEOUT,
        RUNTIME_CRASH,
        SYSTEM_FAULT,
        NOT_EXECUTED
    }

    public SandboxExecutionResult {
        if (status == null) {
            throw new IllegalArgumentException(
                    "Execution status cannot be null.");
        }

        if (output == null) {
            output = "";
        }
    }

    public boolean isSuccess() {
        return status == Status.PASSED;
    }
}
