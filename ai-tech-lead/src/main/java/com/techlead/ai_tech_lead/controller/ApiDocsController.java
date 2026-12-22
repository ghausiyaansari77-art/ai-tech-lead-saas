package com.techlead.ai_tech_lead.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/docs")
public class ApiDocsController {

    @GetMapping("/openapi.json")
    public Map<String, Object> getOpenApiSpec() {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("openapi", "3.1.0");
        spec.put("info", Map.of(
                "title", "AI Tech Lead SaaS — Code Intelligence & Sandbox API",
                "version", "2.0.0",
                "description", "Multi-language Docker code execution, AST static analysis, Gemini AI bug detection & refactoring, and GitHub repository review API."
        ));
        spec.put("paths", Map.of(
                "/api/auth/signup", Map.of("post", Map.of("summary", "Register new developer account with BCrypt & JWT")),
                "/api/auth/login", Map.of("post", Map.of("summary", "Authenticate user and issue unique jti JWT")),
                "/api/projects/create", Map.of("post", Map.of("summary", "Create isolated workspace project")),
                "/api/projects/user/{userId}", Map.of("get", Map.of("summary", "Fetch user-owned projects (403 on cross-account access)")),
                "/api/reviews/analyze", Map.of("post", Map.of("summary", "Run 10-language Docker sandbox + AST + Gemini AI review & diff")),
                "/api/reviews/history", Map.of("get", Map.of("summary", "Fetch authenticated user review history")),
                "/api/reviews/{reviewId}/report", Map.of("get", Map.of("summary", "Download Markdown Code Quality Audit Report")),
                "/api/github/repositories/{owner}/{repo}/review", Map.of("post", Map.of("summary", "Automated AI code review for connected GitHub repository"))
        ));
        spec.put("supportedLanguages", List.of("java", "python", "javascript", "typescript", "c", "c++", "go", "kotlin", "c#", "php"));
        return spec;
    }
}
