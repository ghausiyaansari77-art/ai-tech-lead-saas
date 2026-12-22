package com.techlead.ai_tech_lead.ast;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StaticASTAnalyzerTest {

    private final StaticASTAnalyzer analyzer = new StaticASTAnalyzer();

    @Test
    void shouldReturnUnknownForEmptyCode() {
        AnalysisMetrics result = analyzer.scanStructure("");

        assertEquals("Unknown", result.getCalculatedComplexity());
        assertEquals(0, result.getLoopCount());
    }

    @Test
    void shouldDetectNoLoops() {
        String code = """
                public class Main {
                    public static void main(String[] args) {
                        int a = 10;
                        int b = 20;
                        System.out.println(a + b);
                    }
                }
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(0, result.getLoopCount());
        assertEquals("O(1) - no loops detected",
                result.getCalculatedComplexity());
    }

    @Test
    void shouldDetectSingleLoop() {
        String code = """
                for (int i = 0; i < 10; i++) {
                    System.out.println(i);
                }
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(1, result.getLoopCount());
        assertEquals("O(N)", result.getCalculatedComplexity());
    }

    @Test
    void shouldDetectNestedLoops() {
        String code = """
                for (int i = 0; i < 10; i++) {
                    for (int j = 0; j < 10; j++) {
                        System.out.println(i + j);
                    }
                }
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(2, result.getLoopCount());
        assertEquals("O(N²)", result.getCalculatedComplexity());
    }

    @Test
    void shouldDetectTripleNestedLoops() {
        String code = """
                for (int i = 0; i < 10; i++) {
                    for (int j = 0; j < 10; j++) {
                        for (int k = 0; k < 10; k++) {
                            System.out.println(i + j + k);
                        }
                    }
                }
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(3, result.getLoopCount());
        assertEquals("O(N³) or higher",
                result.getCalculatedComplexity());
    }

    @Test
    void shouldIgnoreLoopsInsideCommentsAndStrings() {
        String code = """
                public class Main {
                    // for (int i = 0; i < 10; i++) {}
                    /*
                     while (true) {}
                    */
                    String message = "for while foreach";
                }
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(0, result.getLoopCount());
        assertEquals("O(1) - no loops detected",
                result.getCalculatedComplexity());
    }

    @Test
    void shouldDetectPythonSumComplexity() {
        String code = """
                def calculate_average(numbers):
                    return sum(numbers) / len(numbers)

                print(calculate_average([10, 20, 30]))
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(0, result.getLoopCount());
        assertEquals("O(N)", result.getCalculatedComplexity());
    }

    @Test
    void shouldDetectSortingComplexity() {
        String code = """
                numbers = [5, 3, 1, 4, 2]
                result = sorted(numbers)
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(0, result.getLoopCount());
        assertEquals("O(N log N)",
                result.getCalculatedComplexity());
    }

    @Test
    void shouldDetectSortingInsideLoop() {
        String code = """
                for numbers in collections:
                    result = sorted(numbers)
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(1, result.getLoopCount());
        assertEquals("O(N² log N)",
                result.getCalculatedComplexity());
    }

    @Test
    void shouldDetectCollectionTraversalInsideLoop() {
        String code = """
                for numbers in collections:
                    total = sum(numbers)
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(1, result.getLoopCount());
        assertEquals("O(N²)",
                result.getCalculatedComplexity());
    }

    @Test
    void shouldIgnoreOperationsInsideCommentsAndStrings() {
        String code = """
                # sum(numbers)
                # sorted(numbers)
                message = "sum(numbers) sorted(numbers)"
                print(message)
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(0, result.getLoopCount());
        assertEquals("O(1) - no loops detected",
                result.getCalculatedComplexity());
    }

    @Test
    void shouldDetectSequentialCollectionOperations() {
        String code = """
                total = sum(numbers)
                smallest = min(numbers)
                largest = max(numbers)
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(0, result.getLoopCount());
        assertEquals("O(N)",
                result.getCalculatedComplexity());
    }

    @Test
    void shouldTreatScalarMathOperationsAsConstantTime() {
        String code = """
                int smallest = Math.min(a, b);
                int largest = Math.max(a, b);
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(0, result.getLoopCount());
        assertEquals("O(1) - no loops detected",
                result.getCalculatedComplexity());
    }

    @Test
    void shouldDetectLinearTwoPointerComplexity() {
        String code = """
                class Solution {
                    public int maxArea(int[] height) {
                        int left = 0;
                        int right = height.length - 1;
                        int maxWater = 0;

                        while (left < right) {
                            int area = (right - left)
                                    * Math.min(height[left], height[right]);

                            maxWater = Math.max(maxWater, area);

                            if (height[left] < height[right]) {
                                left++;
                            } else {
                                right--;
                            }
                        }

                        return maxWater;
                    }
                }
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(1, result.getLoopCount());
        assertEquals("O(N)", result.getCalculatedComplexity());
    }

    @Test
    void shouldPreservePythonMinMaxTraversalComplexity() {
        String code = """
                for numbers in collections:
                    smallest = min(numbers)
                    largest = max(numbers)
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(1, result.getLoopCount());
        assertEquals("O(N²)", result.getCalculatedComplexity());
    }

    @Test
    void shouldPreserveNestedLoopComplexityWithMathOperations() {
        String code = """
                for (int i = 0; i < n; i++) {
                    for (int j = 0; j < n; j++) {
                        int value = Math.max(i, j);
                    }
                }
                """;

        AnalysisMetrics result = analyzer.scanStructure(code);

        assertEquals(2, result.getLoopCount());
        assertEquals("O(N²)", result.getCalculatedComplexity());
    }
}