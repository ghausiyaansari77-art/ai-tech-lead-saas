package com.techlead.ai_tech_lead.score;

import com.techlead.ai_tech_lead.ast.AnalysisMetrics;
import com.techlead.ai_tech_lead.compiler.ExecutionMetrics;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class ScoreCalculator {

    private static final double CORRECTNESS_WEIGHT = 0.30;
    private static final double PERFORMANCE_WEIGHT = 0.25;
    private static final double SECURITY_WEIGHT = 0.25;
    private static final double MAINTAINABILITY_WEIGHT = 0.20;

    public Map<String, Integer> calculatePlatformScore(
            ExecutionMetrics executionMetrics,
            AnalysisMetrics astMetrics,
            String code) {

        if (executionMetrics == null
                || astMetrics == null
                || code == null) {
            throw new IllegalArgumentException(
                    "Execution metrics, analysis metrics and code are required.");
        }

        Map<String, Integer> scores = new HashMap<>();

        int correctness = calculateCorrectness(executionMetrics);
        int performance = calculatePerformance(
                executionMetrics,
                astMetrics);
        int security = calculateSecurity(code);
        int maintainability = calculateMaintainability(code);

        boolean executionSkipped = "NOT_EXECUTED".equals(
                normalize(executionMetrics.getRuntimeStatus()));

        double weightedScore;

        if (executionSkipped) {

            weightedScore = (performance * PERFORMANCE_WEIGHT
                    + security * SECURITY_WEIGHT
                    + maintainability * MAINTAINABILITY_WEIGHT)
                    / (PERFORMANCE_WEIGHT
                            + SECURITY_WEIGHT
                            + MAINTAINABILITY_WEIGHT);

        } else {

            weightedScore = correctness * CORRECTNESS_WEIGHT
                    + performance * PERFORMANCE_WEIGHT
                    + security * SECURITY_WEIGHT
                    + maintainability * MAINTAINABILITY_WEIGHT;
        }

        scores.put("correctness", correctness);
        scores.put("performance", performance);
        scores.put("security", security);
        scores.put("maintainability", maintainability);
        scores.put("finalScore", clamp((int) Math.round(weightedScore)));

        return scores;
    }

    private int calculateCorrectness(ExecutionMetrics metrics) {

        String status = normalize(metrics.getRuntimeStatus());
        if ("NOT_EXECUTED".equals(status))
            return -1;

        if ("COMPILATION_FAILED".equals(status))
            return 0;
        if ("EXECUTION_TIMEOUT".equals(status))
            return 25;
        if ("RUNTIME_CRASH".equals(status))
            return 35;

        if ("PASSED".equals(status) && metrics.isSuccess()) {
            return 100;
        }

        return 20;
    }

    private int calculatePerformance(
            ExecutionMetrics executionMetrics,
            AnalysisMetrics analysisMetrics) {

        String complexity = normalize(
                analysisMetrics.getCalculatedComplexity());

        int score;

        if (complexity.startsWith("O(1)")) {
            score = 100;

        } else if (complexity.startsWith("O(LOG N)")
                || complexity.startsWith("O(LOGN)")) {
            score = 95;

        } else if (complexity.startsWith("O(N LOG N)")
                || complexity.startsWith("O(NLOGN)")) {
            score = 75;

        } else if (complexity.startsWith("O(N^3)")
                || complexity.startsWith("O(N3)")) {
            score = 30;

        } else if (complexity.startsWith("O(N^2)")
                || complexity.startsWith("O(N2)")) {
            score = 50;

        } else if (complexity.startsWith("O(N)")) {
            score = 85;

        } else {
            score = 60;
        }

        // Docker startup and compilation time are included in the
        // current duration metric. Therefore, duration is not used
        // as a performance penalty until program-only timing exists.

        if (!executionMetrics.isSuccess()
                && !"NOT_EXECUTED".equals(
                        normalize(executionMetrics.getRuntimeStatus()))) {

            score = Math.min(score, 40);
        }

        return clamp(score);
    }

    private int calculateSecurity(String code) {

        String normalized = code.toLowerCase(Locale.ROOT);

        int score = 100;

        if (normalized.contains("runtime.getruntime().exec")
                || normalized.contains("processbuilder")) {
            score -= 35;
        }

        if (normalized.contains("secret_key")
                || normalized.contains("apikey")
                || normalized.contains("api_key")
                || normalized.contains("password")) {
            score -= 25;
        }

        if (normalized.contains("select * from")
                && normalized.contains("\" +")) {
            score -= 20;
        }

        return clamp(score);
    }

    private int calculateMaintainability(String code) {

        int score = 100;

        if (code.length() > 10_000) {
            score -= 25;
        } else if (code.length() > 5_000) {
            score -= 15;
        }

        String[] lines = code.split("\\R", -1);

        int longLines = 0;

        for (String line : lines) {
            if (line.length() > 140) {
                longLines++;
            }
        }

        if (longLines >= 10) {
            score -= 15;
        } else if (longLines >= 5) {
            score -= 8;
        }

        if (lines.length > 500) {
            score -= 15;
        } else if (lines.length > 250) {
            score -= 8;
        }

        return clamp(score);
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return "";
        }

        return value.trim()
                .toUpperCase(Locale.ROOT)
                .replace("²", "^2")
                .replace("³", "^3")
                .replaceAll("\\s+", " ");
    }

    private int clamp(int score) {
        return Math.max(0, Math.min(100, score));
    }
}