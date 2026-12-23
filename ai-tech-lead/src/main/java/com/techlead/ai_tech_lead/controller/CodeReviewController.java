package com.techlead.ai_tech_lead.controller;

import com.techlead.ai_tech_lead.ast.AnalysisMetrics;
import com.techlead.ai_tech_lead.ast.StaticASTAnalyzer;
import com.techlead.ai_tech_lead.compiler.CompilerEngine;
import com.techlead.ai_tech_lead.compiler.ExecutionMetrics;
import com.techlead.ai_tech_lead.model.CodeReview;
import com.techlead.ai_tech_lead.model.WorkspaceProject;
import com.techlead.ai_tech_lead.repository.CodeReviewRepository;
import com.techlead.ai_tech_lead.repository.WorkspaceProjectRepository;
import com.techlead.ai_tech_lead.score.ScoreCalculator;
import com.techlead.ai_tech_lead.service.GeminiService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;

@RestController
@RequestMapping("/api/reviews")
public class CodeReviewController {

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
            "php");

    private final GeminiService geminiService;
    private final CodeReviewRepository repository;
    private final WorkspaceProjectRepository projectRepository;
    private final CompilerEngine compilerEngine;
    private final StaticASTAnalyzer astAnalyzer;
    private final ScoreCalculator scoreCalculator;
    @Value("${sandbox.enabled:true}")
private boolean sandboxEnabled = true;

    public CodeReviewController(
            GeminiService geminiService,
            CodeReviewRepository repository,
            WorkspaceProjectRepository projectRepository,
            CompilerEngine compilerEngine,
            StaticASTAnalyzer astAnalyzer,
            ScoreCalculator scoreCalculator) {

        this.geminiService = geminiService;
        this.repository = repository;
        this.projectRepository = projectRepository;
        this.compilerEngine = compilerEngine;
        this.astAnalyzer = astAnalyzer;
        this.scoreCalculator = scoreCalculator;
    }

    @PostMapping(value = "/analyze", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> analyzeCode(
            @RequestBody(required = false) Map<String, String> request,
            Authentication authentication) {

        return analyzeInternal(request, authentication, false);
    }

    ResponseEntity<?> analyzeRepositoryCode(
            Map<String, String> request,
            Authentication authentication) {

        return analyzeInternal(request, authentication, true);
    }

    private ResponseEntity<?> analyzeInternal(
            Map<String, String> request,
            Authentication authentication,
            boolean staticOnly) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof String userId)) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }

        if (request == null) {
            return error(HttpStatus.BAD_REQUEST, "Request body is required.");
        }

        String requestedLanguage = request.get("language");
        String code = request.get("code");
        String inputData = request.get("inputData");
        String projectId = request.get("projectId");

        if (requestedLanguage == null || requestedLanguage.isBlank()
                || code == null || code.isBlank()) {
            return error(
                    HttpStatus.BAD_REQUEST,
                    "Language and source code are required.");
        }

        String language = normalizeLanguage(requestedLanguage);

        if (!SUPPORTED_LANGUAGES.contains(language)) {
            return error(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported language: " + requestedLanguage);
        }

        if (code.getBytes(StandardCharsets.UTF_8).length > MAX_SOURCE_BYTES) {
            return error(
                    HttpStatus.BAD_REQUEST,
                    "Source code exceeds the 64 KB limit.");
        }

        String safeInput = inputData == null ? "" : inputData;

        if (safeInput.getBytes(StandardCharsets.UTF_8).length > MAX_INPUT_BYTES) {
            return error(
                    HttpStatus.BAD_REQUEST,
                    "Input data exceeds the 16 KB limit.");
        }

        if (projectId != null && !projectId.isBlank()) {
            WorkspaceProject project = projectRepository.findById(projectId).orElse(null);

            if (project == null) {
                return error(HttpStatus.NOT_FOUND, "Project not found.");
            }

            if (!userId.equals(project.getUserId())) {
                return error(
                        HttpStatus.FORBIDDEN,
                        "You cannot review code for this project.");
            }
        } else {
            projectId = null;
        }

        // Execute standalone code or perform static-only repository review.
        ExecutionMetrics executionMetrics;

       if (staticOnly || !sandboxEnabled) {

            executionMetrics = new ExecutionMetrics();

            executionMetrics.setSuccess(false);
            executionMetrics.setRuntimeStatus("NOT_EXECUTED");

           executionMetrics.setConsoleLogs(
        staticOnly
                ? "Execution skipped: repository files are reviewed independently using static and AI analysis."
                : "Runtime execution is disabled in this deployment. Static and AI analysis remain available.");

            executionMetrics.setExecutionDurationMs(0.0);
            executionMetrics.setMemoryConsumptionMb(0.0);

        } else {

            executionMetrics = compilerEngine.runSandbox(language, code, safeInput);
        }

        // Static analysis currently uses heuristic source inspection.
        AnalysisMetrics astMetrics = astAnalyzer.scanStructure(code);

        Map<String, Integer> scoreBreakdown = scoreCalculator.calculatePlatformScore(
                executionMetrics,
                astMetrics,
                code);

        // AI reviews the actual submitted source, without injecting
        // Java-specific comments into Python, C++, Go, or other code.
        Map<String, Object> aiResult = geminiService.reviewCode(language, code);

        Object feedbackValue = aiResult.get("feedback");

        String feedback = feedbackValue instanceof String value
                ? value
                : "AI feedback is currently unavailable.";

        CodeReview review = new CodeReview();

        review.setProgrammingLanguage(language);
        review.setSubmittedCode(code);
        review.setAiFeedback(feedback);
        Object aiScoreValue = aiResult.get("score");

        if (aiScoreValue instanceof Number number) {
            double score = number.doubleValue();

            if (Double.isFinite(score)
                    && score >= 0
                    && score <= 100) {
                review.setAiScore(number.intValue());
            }
        }

        review.setProjectId(projectId);
        review.setUserId(userId);

        review.setScore(scoreBreakdown.get("finalScore"));
        review.setCorrectnessScore(scoreBreakdown.get("correctness"));
        review.setPerformanceScore(scoreBreakdown.get("performance"));
        review.setSecurityScore(scoreBreakdown.get("security"));
        review.setMaintainabilityScore(scoreBreakdown.get("maintainability"));

        review.setCompilationSuccess(
                "PASSED".equals(executionMetrics.getRuntimeStatus()));

        review.setExecutionStage(executionMetrics.getRuntimeStatus());
        review.setCompilerConsoleOutput(executionMetrics.getConsoleLogs());
        review.setRuntimeDurationMs(executionMetrics.getExecutionDurationMs());

        review.setCalculatedComplexity(
                astMetrics.getCalculatedComplexity());

        review.setCodeExplanation(String.valueOf(aiResult.getOrDefault("codeExplanation", "")));
        review.setEstimatedTimeComplexity(
                String.valueOf(aiResult.getOrDefault("estimatedTimeComplexity", astMetrics.getCalculatedComplexity())));
        review.setEstimatedSpaceComplexity(
                aiResult.get("estimatedSpaceComplexity") instanceof String value
                        && !value.isBlank()
                                ? value
                                : "Not measured");
        review.setImprovedCode(
                aiResult.get("improvedCode") instanceof String value
                        && !value.isBlank()
                                ? value
                                : "");
        if (aiResult.get("bugsDetected") instanceof List<?> bugsList) {
            @SuppressWarnings("unchecked")
            List<Map<String, String>> typedBugs = (List<Map<String, String>>) bugsList;
            review.setBugsDetected(typedBugs);
        }
        if (aiResult.get("securityVulnerabilities") instanceof List<?> secList) {
            @SuppressWarnings("unchecked")
            List<String> typedSec = (List<String>) secList;
            review.setSecurityVulnerabilities(typedSec);
        }
        if (aiResult.get("refactoringSuggestions") instanceof List<?> refList) {
            @SuppressWarnings("unchecked")
            List<String> typedRef = (List<String>) refList;
            review.setRefactoringSuggestions(typedRef);
        }

        CodeReview savedReview = repository.save(review);

        return ResponseEntity.status(HttpStatus.CREATED).body(savedReview);
    }

    @GetMapping("/history")
    public ResponseEntity<?> getReviewHistory(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof String userId)) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }

        List<CodeReview> history = repository.findByUserId(userId);

        return ResponseEntity.ok(history);
    }

    @GetMapping("/{reviewId}/report")
    public ResponseEntity<?> downloadQualityReport(
            @PathVariable String reviewId,
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof String userId)) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }

        CodeReview review = repository.findById(reviewId).orElse(null);
        if (review == null) {
            return error(HttpStatus.NOT_FOUND, "Code review not found.");
        }
        if (!userId.equals(review.getUserId())) {
            return error(HttpStatus.FORBIDDEN, "You cannot access another user's code review report.");
        }

        String report = "# AI Tech Lead — Code Quality Audit Report\n\n"
                + "- **Review ID:** " + review.getId() + "\n"
                + "- **Language:** " + review.getProgrammingLanguage() + "\n"
                + ("NOT_EXECUTED".equals(review.getExecutionStage())
                        ? "- **Static Quality Score:** "
                        : "- **Overall Score:** ")
                + review.getScore() + " / 100\n"
                + "- **Sub-Scores:** Correctness="
                + ("NOT_EXECUTED".equals(review.getExecutionStage())
                        ? "N/A (Not evaluated)"
                        : String.valueOf(review.getCorrectnessScore()))
                + " | Performance=" + review.getPerformanceScore()
                + " | Security=" + review.getSecurityScore()
                + " | Maintainability=" + review.getMaintainabilityScore() + "\n"
                + "- **Execution Status:** "
                + ("NOT_EXECUTED".equals(review.getExecutionStage())
                        ? "NOT EXECUTED (Static-only review; runtime not measured)"
                        : review.getExecutionStage()
                                + " (" + review.getRuntimeDurationMs() + " ms)")
                + "\n"
                + "- **Complexity:** Time=" + review.getEstimatedTimeComplexity()
                + " | Space=" + review.getEstimatedSpaceComplexity() + "\n\n"
                + "## Executive Summary\n" + review.getAiFeedback() + "\n\n"
                + "## Code Explanation\n" + (review.getCodeExplanation() != null ? review.getCodeExplanation() : "N/A")
                + "\n\n"
                + "## Refactored / Improved Code\n```" + review.getProgrammingLanguage() + "\n"
                + (review.getImprovedCode() != null ? review.getImprovedCode() : review.getSubmittedCode()) + "\n```\n";

        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"ai-tech-lead-report-" + reviewId + ".md\"")
                .contentType(MediaType.TEXT_MARKDOWN)
                .body(report);
    }

    private String normalizeLanguage(String language) {

        String normalized = language.trim().toLowerCase(Locale.ROOT);

        return switch (normalized) {
            case "js" -> "javascript";
            case "ts" -> "typescript";
            case "py", "python3" -> "python";
            case "cpp", "c plus plus" -> "c++";
            case "csharp", "c sharp", "c-sharp" -> "c#";
            default -> normalized;
        };
    }

    private ResponseEntity<Map<String, String>> error(
            HttpStatus status,
            String message) {

        return ResponseEntity.status(status)
                .body(Map.of("error", message));
    }
}