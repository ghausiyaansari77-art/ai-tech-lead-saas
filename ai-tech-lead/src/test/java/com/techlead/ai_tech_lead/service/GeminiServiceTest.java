package com.techlead.ai_tech_lead.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GeminiServiceTest {

        private static final String API_URL = "https://example.test/gemini";

        private GeminiService service;
        private MockRestServiceServer server;

        private final ObjectMapper objectMapper = new ObjectMapper();

        @BeforeEach
        void setUp() {

                service = new GeminiService();

                ReflectionTestUtils.setField(
                                service, "apiKey", "test-key");

                ReflectionTestUtils.setField(
                                service, "apiUrl", API_URL);

                RestTemplate restTemplate = (RestTemplate) ReflectionTestUtils.getField(
                                service, "restTemplate");

                assertNotNull(restTemplate);

                server = MockRestServiceServer
                                .bindTo(restTemplate)
                                .build();
        }

        @Test
        void shouldParseValidStructuredResponse() throws Exception {

                String review = """
                                {
                                    "score": 90,
                                    "summary": "Clean implementation.",
                                    "codeExplanation": "Prints a number.",
                                    "estimatedTimeComplexity": "O(1)",
                                    "estimatedSpaceComplexity": "O(1)",
                                    "bugsDetected": [],
                                    "securityVulnerabilities": [],
                                    "refactoringSuggestions": ["Add documentation"],
                                    "improvedCode": "print(30)"
                                }
                                """;

                server.expect(requestTo(API_URL))
                                .andExpect(method(HttpMethod.POST))
                                .andExpect(header("x-goog-api-key", "test-key"))
                                .andRespond(withSuccess(
                                                geminiResponse(review),
                                                MediaType.APPLICATION_JSON));

                Map<String, Object> result = service.reviewCode("python", "print(10 + 20)");

                assertEquals(true, result.get("aiReviewAvailable"));
                assertEquals(90, result.get("score"));
                assertEquals("Clean implementation.", result.get("feedback"));
                assertEquals("Prints a number.", result.get("codeExplanation"));
                assertEquals("O(1)", result.get("estimatedTimeComplexity"));
                assertEquals("O(1)", result.get("estimatedSpaceComplexity"));
                assertEquals("print(30)", result.get("improvedCode"));
                assertEquals(
                                List.of("Add documentation"),
                                result.get("refactoringSuggestions"));

                server.verify();
        }

        @Test
        void shouldHandleInvalidJsonResponse() throws Exception {

                server.expect(requestTo(API_URL))
                                .andRespond(withSuccess(
                                                geminiResponse("{ invalid JSON"),
                                                MediaType.APPLICATION_JSON));

                Map<String, Object> result = service.reviewCode("python", "print(30)");

                assertUnavailable(result);

                assertTrue(result.get("feedback").toString()
                                .contains("invalid structured response"));

                server.verify();
        }

        @Test
        void shouldHandleServiceUnavailable() {

                server.expect(
                                org.springframework.test.web.client.ExpectedCount.times(3),
                                requestTo(API_URL))
                                .andRespond(withStatus(
                                                HttpStatus.SERVICE_UNAVAILABLE));

                Map<String, Object> result = service.reviewCode("python", "print(30)");

                assertUnavailable(result);

                server.verify();
        }

        @Test
        void shouldHandleRateLimitResponse() {

                server.expect(requestTo(API_URL))
                                .andRespond(withStatus(
                                                HttpStatus.TOO_MANY_REQUESTS));

                Map<String, Object> result = service.reviewCode("python", "print(30)");

                assertUnavailable(result);

                server.verify();
        }

        @Test
        void shouldHandleMissingCandidates() {

                server.expect(requestTo(API_URL))
                                .andRespond(withSuccess(
                                                "{\"candidates\":[]}",
                                                MediaType.APPLICATION_JSON));

                Map<String, Object> result = service.reviewCode("python", "print(30)");

                assertUnavailable(result);

                server.verify();
        }

        @Test
        void shouldRejectEmptyCode() {

                Map<String, Object> result = service.reviewCode("python", "");

                assertUnavailable(result);

                server.verify();
        }

        @Test
        void shouldRejectOversizedCode() {

                String code = "a".repeat(65537);

                Map<String, Object> result = service.reviewCode("python", code);

                assertUnavailable(result);

                server.verify();
        }

        @Test
        void shouldHandleMissingApiConfiguration() {

                ReflectionTestUtils.setField(
                                service, "apiKey", "");

                Map<String, Object> result = service.reviewCode("python", "print(30)");

                assertUnavailable(result);

                server.verify();
        }

        private void assertUnavailable(Map<String, Object> result) {

                assertEquals(false, result.get("aiReviewAvailable"));
                assertEquals(0, result.get("score"));
                assertFalse(result.containsKey("improvedCode"));

                assertEquals(List.of(), result.get("bugsDetected"));
                assertEquals(List.of(), result.get("securityVulnerabilities"));
                assertEquals(List.of(), result.get("refactoringSuggestions"));
        }

        private String geminiResponse(String review) throws Exception {

                return objectMapper.writeValueAsString(
                                Map.of(
                                                "candidates", List.of(
                                                                Map.of(
                                                                                "content", Map.of(
                                                                                                "parts", List.of(
                                                                                                                Map.of("text", review)))))));
        }
}