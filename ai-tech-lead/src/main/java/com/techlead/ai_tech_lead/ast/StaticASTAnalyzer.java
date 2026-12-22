package com.techlead.ai_tech_lead.ast;

import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class StaticASTAnalyzer {

    private static final Pattern LOOP_PATTERN = Pattern.compile(
            "\\b(for|while|foreach)\\b",
            Pattern.CASE_INSENSITIVE);

    // Common operations that may traverse a collection.
    private static final Pattern LINEAR_OPERATION_PATTERN = Pattern.compile(
            "\\b(sum|min|max|any|all|map|filter|reduce|"
                    + "enumerate|zip|forEach|indexOf|lastIndexOf|"
                    + "includes|count|find|findIndex|"
                    + "collect|toArray)\\s*\\(");
    // Scalar Math.min and Math.max operations are constant-time.
    private static final Pattern CONSTANT_TIME_MATH_PATTERN = Pattern.compile(
            "\\bMath\\s*\\.\\s*(?:min|max)\\s*\\(");

    // Common sorting operations.
    private static final Pattern SORTING_PATTERN = Pattern.compile(
            "\\b(sorted|sort|parallelSort|"
                    + "OrderBy|OrderByDescending|"
                    + "sortBy|sortedBy)\\s*\\(");

    public AnalysisMetrics scanStructure(String code) {

        AnalysisMetrics metrics = new AnalysisMetrics();

        if (code == null || code.isBlank()) {
            metrics.setLoopCount(0);
            metrics.setCalculatedComplexity("Unknown");
            metrics.setReason("No source code provided.");
            return metrics;
        }

        String sanitizedCode = removeCommentsAndStrings(code);

        String[] lines = sanitizedCode.split("\\R");

        int totalLoops = 0;
        int maxNestedDepth = 0;
        int braceDepth = 0;

        int linearOperations = 0;
        int sortingOperations = 0;

        int maxLinearDepth = 0;
        int maxSortingDepth = 0;

        Deque<Integer> activeBraceLoops = new ArrayDeque<>();
        Deque<Integer> activeIndentLoops = new ArrayDeque<>();

        for (String line : lines) {

            String trimmed = line.trim();

            if (trimmed.isEmpty()) {
                continue;
            }

            int indent = countIndentation(line);

            while (!activeIndentLoops.isEmpty()
                    && indent <= activeIndentLoops.peek()) {
                activeIndentLoops.pop();
            }

            while (!activeBraceLoops.isEmpty()
                    && braceDepth < activeBraceLoops.peek()) {
                activeBraceLoops.pop();
            }

            Matcher matcher = LOOP_PATTERN.matcher(trimmed);

            int loopsOnLine = 0;

            while (matcher.find()) {
                loopsOnLine++;
            }

            int currentDepth = Math.max(
                    activeBraceLoops.size(),
                    activeIndentLoops.size());

            // Existing loop detection.
            if (loopsOnLine > 0) {

                totalLoops += loopsOnLine;

                int estimatedDepth = currentDepth + loopsOnLine;

                maxNestedDepth = Math.max(
                        maxNestedDepth,
                        estimatedDepth);

                if (trimmed.endsWith(":")) {
                    activeIndentLoops.push(indent);
                }

                if (trimmed.contains("{")) {

                    int opening = countCharacters(trimmed, '{');

                    int closing = countCharacters(trimmed, '}');

                    if (opening > closing) {
                        activeBraceLoops.push(
                                braceDepth + opening);
                    }
                }
            }

            // Exclude constant-time scalar Math operations
            // from collection traversal detection.
            String traversalCode = CONSTANT_TIME_MATH_PATTERN
                    .matcher(trimmed)
                    .replaceAll("(");

            // Detect common collection traversal operations.
            Matcher linearMatcher = LINEAR_OPERATION_PATTERN.matcher(traversalCode);
            while (linearMatcher.find()) {

                linearOperations++;

                maxLinearDepth = Math.max(
                        maxLinearDepth,
                        currentDepth + 1);
            }

            // Detect common sorting operations.
            Matcher sortingMatcher = SORTING_PATTERN.matcher(trimmed);

            while (sortingMatcher.find()) {

                sortingOperations++;

                maxSortingDepth = Math.max(
                        maxSortingDepth,
                        currentDepth);
            }

            braceDepth += countCharacters(trimmed, '{');
            braceDepth -= countCharacters(trimmed, '}');

            braceDepth = Math.max(0, braceDepth);
        }

        metrics.setLoopCount(totalLoops);

        int effectiveDepth = Math.max(
                maxNestedDepth,
                maxLinearDepth);

        // Sorting inside nested loops.
        if (sortingOperations > 0
                && maxSortingDepth >= 2
                && maxSortingDepth + 1 >= effectiveDepth) {

            metrics.setCalculatedComplexity(
                    "O(N^" + (maxSortingDepth + 1) + " log N)");

            metrics.setReason(
                    "Potential sorting operation inside nested loops. "
                            + "Actual complexity depends on input sizes, "
                            + "sorting implementation and loop bounds.");

        } else if (effectiveDepth >= 3) {

            metrics.setCalculatedComplexity(
                    "O(N³) or higher");

            metrics.setReason(
                    "Potentially three or more nested processing levels "
                            + "detected. This is a heuristic estimate, "
                            + "not a formal complexity proof.");

        } else if (sortingOperations > 0
                && maxSortingDepth == 1) {

            metrics.setCalculatedComplexity(
                    "O(N² log N)");

            metrics.setReason(
                    "Potential sorting operation inside a loop. "
                            + "Actual complexity depends on input sizes "
                            + "and sorting implementation.");

        } else if (effectiveDepth == 2) {

            metrics.setCalculatedComplexity("O(N²)");

            metrics.setReason(
                    "Potentially nested loops or collection traversal "
                            + "operations detected. "
                            + "Actual complexity depends on loop bounds "
                            + "and operation implementations.");

        } else if (sortingOperations > 0) {

            metrics.setCalculatedComplexity("O(N log N)");

            metrics.setReason(
                    "Common sorting operation detected. "
                            + "O(N log N) is a typical sorting estimate, "
                            + "not a guaranteed worst-case bound.");

        } else if (totalLoops > 0) {

            metrics.setCalculatedComplexity("O(N)");

            metrics.setReason(
                    "Loop constructs detected. "
                            + "Actual complexity depends on loop bounds "
                            + "and conditions.");

        } else if (linearOperations > 0) {

            metrics.setCalculatedComplexity("O(N)");

            metrics.setReason(
                    "Potential collection traversal operation detected. "
                            + "The estimate assumes the operation processes "
                            + "an input collection of size N.");

        } else {

            metrics.setCalculatedComplexity(
                    "O(1) - no loops detected");

            metrics.setReason(
                    "No supported loop or collection traversal "
                            + "constructs detected. "
                            + "Recursion, external function calls and other "
                            + "complexity sources are not fully evaluated.");
        }

        return metrics;
    }

    private String removeCommentsAndStrings(String code) {

        StringBuilder result = new StringBuilder();

        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        boolean escaped = false;

        for (int i = 0; i < code.length(); i++) {

            char current = code.charAt(i);

            char next = i + 1 < code.length()
                    ? code.charAt(i + 1)
                    : '\0';

            if (inLineComment) {

                if (current == '\n' || current == '\r') {
                    inLineComment = false;
                    result.append(current);
                } else {
                    result.append(' ');
                }

                continue;
            }

            if (inBlockComment) {

                if (current == '*' && next == '/') {

                    inBlockComment = false;
                    result.append("  ");
                    i++;

                } else {

                    result.append(
                            current == '\n' || current == '\r'
                                    ? current
                                    : ' ');
                }

                continue;
            }

            if (inSingleQuote || inDoubleQuote) {

                if (escaped) {

                    escaped = false;

                } else if (current == '\\') {

                    escaped = true;

                } else if (inSingleQuote && current == '\'') {

                    inSingleQuote = false;

                } else if (inDoubleQuote && current == '"') {

                    inDoubleQuote = false;
                }

                result.append(
                        current == '\n' || current == '\r'
                                ? current
                                : ' ');

                continue;
            }

            if (current == '/' && next == '/') {

                inLineComment = true;
                result.append("  ");
                i++;
                continue;
            }

            if (current == '/' && next == '*') {

                inBlockComment = true;
                result.append("  ");
                i++;
                continue;
            }

            if (current == '#') {

                inLineComment = true;
                result.append(' ');
                continue;
            }

            if (current == '\'') {

                inSingleQuote = true;
                result.append(' ');
                continue;
            }

            if (current == '"') {

                inDoubleQuote = true;
                result.append(' ');
                continue;
            }

            result.append(current);
        }

        return result.toString();
    }

    private int countIndentation(String line) {

        int indentation = 0;

        for (char character : line.toCharArray()) {

            if (character == ' ') {

                indentation++;

            } else if (character == '\t') {

                indentation += 4;

            } else {

                break;
            }
        }

        return indentation;
    }

    private int countCharacters(String text, char target) {

        int count = 0;

        for (int i = 0; i < text.length(); i++) {

            if (text.charAt(i) == target) {
                count++;
            }
        }

        return count;
    }
}