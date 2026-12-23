package com.techlead.ai_tech_lead.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.client.RestClientResponseException;
import com.techlead.ai_tech_lead.model.User;
import com.techlead.ai_tech_lead.repository.UserRepository;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.*;
import com.techlead.ai_tech_lead.service.GitHubTokenEncryptionService;

@RestController
@RequestMapping("/api/github")
public class GitHubReviewController {

    private static final int MAX_FILES = 10;
    private static final int MAX_SOURCE_SIZE = 64 * 1024;

    private static final Map<String, String> LANGUAGE_EXTENSIONS = Map.ofEntries(
            Map.entry(".java", "java"),
            Map.entry(".py", "python"),
            Map.entry(".js", "javascript"),
            Map.entry(".ts", "typescript"),
            Map.entry(".c", "c"),
            Map.entry(".cpp", "c++"),
            Map.entry(".cc", "c++"),
            Map.entry(".cxx", "c++"),
            Map.entry(".go", "go"),
            Map.entry(".kt", "kotlin"),
            Map.entry(".cs", "c#"),
            Map.entry(".php", "php"));

    private static final Set<String> IGNORED_DIRECTORIES = Set.of(
            "node_modules",
            "vendor",
            "target",
            "build",
            "dist",
            ".git",
            ".gradle");

    private final UserRepository userRepository;
    private final GitHubTokenEncryptionService tokenEncryptionService;
    private final CodeReviewController codeReviewController;
    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

   public GitHubReviewController(
        UserRepository userRepository,
        CodeReviewController codeReviewController,
        GitHubTokenEncryptionService tokenEncryptionService) {

    this.userRepository = userRepository;
    this.codeReviewController = codeReviewController;
    this.tokenEncryptionService = tokenEncryptionService;

        this.restClient = RestClient.builder()
                .defaultHeader("Accept", "application/vnd.github+json")
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
                .build();
    }

    @PostMapping("/repositories/{owner}/{repo}/review")
    public ResponseEntity<?> reviewRepository(
            @PathVariable String owner,
            @PathVariable String repo,
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof String userId)) {

            return error(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required.");
        }

        User user = userRepository.findById(userId).orElse(null);

        if (user == null
                || user.getGitHubToken() == null
                || user.getGitHubToken().isBlank()) {

            return error(
                    HttpStatus.UNAUTHORIZED,
                    "Connect your GitHub account first.");
        }

        if (!owner.matches("[A-Za-z0-9-]{1,39}")
                || !repo.matches("[A-Za-z0-9._-]{1,100}")) {

            return error(
                    HttpStatus.BAD_REQUEST,
                    "Invalid repository name.");
        }

        String stage = "token decryption";

try {
    String token = tokenEncryptionService.decrypt(user.getGitHubToken());
    stage = "repository metadata";

            // 1. Verify repository access.
            JsonNode repository = githubGet(
                    "https://api.github.com/repos/" + owner + "/" + repo,
                    token);

            String fullName = repository.path("full_name").asText();
            String branch = repository.path("default_branch").asText();

            if (fullName.isBlank() || branch.isBlank()) {
                return error(
                        HttpStatus.BAD_REQUEST,
                        "Repository information unavailable.");
            }

            // 2. Fetch repository tree.
            String treeUrl = "https://api.github.com/repos/"
                    + owner + "/" + repo
                    + "/git/trees/"
                    + encodePath(branch)
                    + "?recursive=1";

            stage = "repository tree";

            JsonNode tree = githubGet(treeUrl, token);

            if (!tree.path("tree").isArray()) {
                return error(
                        HttpStatus.BAD_GATEWAY,
                        "Invalid GitHub repository tree response.");
            }

            if (tree.path("truncated").asBoolean()) {
                return error(
                        HttpStatus.BAD_REQUEST,
                        "Repository is too large for a complete review.");
            }

            // 3. Identify supported source files.
            List<JsonNode> sourceFiles = new ArrayList<>();

            for (JsonNode entry : tree.path("tree")) {

                if (!"blob".equals(entry.path("type").asText())) {
                    continue;
                }

                String path = entry.path("path").asText();

                if (path.isBlank() || isIgnoredPath(path)) {
                    continue;
                }

                if (getLanguage(path) == null) {
                    continue;
                }

                long fileSize = entry.path("size").asLong(-1);

                if (fileSize < 0 || fileSize > MAX_SOURCE_SIZE) {
                    continue;
                }

                sourceFiles.add(entry);
            }

            if (sourceFiles.isEmpty()) {
                return error(
                        HttpStatus.BAD_REQUEST,
                        "No supported source files found in this repository.");
            }

            // 4. Prepare authenticated internal review request.
            Authentication internalAuthentication = new UsernamePasswordAuthenticationToken(
                    userId,
                    null,
                    Collections.emptyList());

            List<Map<String, Object>> fileReviews = new ArrayList<>();

            int filesProcessed = 0;
            int successfulReviews = 0;

            // 5. Review files independently.
            // This avoids combining different programming languages
            // into one source file and causing compilation conflicts.

            for (JsonNode file : sourceFiles) {

                if (filesProcessed >= MAX_FILES) {
                    break;
                }

                String path = file.path("path").asText();
                String language = getLanguage(path);
                String sha = file.path("sha").asText();

                if (sha.isBlank()) {
                    continue;
                }

                try {

                    JsonNode blob = githubGet(
                            "https://api.github.com/repos/"
                                    + owner + "/" + repo
                                    + "/git/blobs/" + sha,
                            token);

                    if (!blob.hasNonNull("content")) {
                        continue;
                    }

                    String encodedContent = blob.path("content")
                            .asText()
                            .replaceAll("\\s", "");

                    byte[] decoded = Base64.getDecoder()
                            .decode(encodedContent);

                    if (decoded.length == 0
                            || decoded.length > MAX_SOURCE_SIZE) {
                        continue;
                    }

                    String sourceCode = new String(
                            decoded,
                            StandardCharsets.UTF_8);

                    if (sourceCode.isBlank()) {
                        continue;
                    }

                    Map<String, String> request = new HashMap<>();

                    request.put("language", language);
                    request.put("code", sourceCode);
                    request.put("inputData", "");
                    request.put("projectId", "");
                    //request.put("reviewMode", "STATIC_ONLY");

                   ResponseEntity<?> reviewResult = codeReviewController.analyzeRepositoryCode(
        request,
        internalAuthentication);

                    filesProcessed++;

                    Map<String, Object> fileResult = new LinkedHashMap<>();

                    fileResult.put("file", path);
                    fileResult.put("language", language);

                    fileResult.put(
                            "status",
                            reviewResult.getStatusCode().is2xxSuccessful()
                                    ? "REVIEWED"
                                    : "FAILED");

                    fileResult.put("review", reviewResult.getBody());

                    fileReviews.add(fileResult);

                    if (reviewResult.getStatusCode().is2xxSuccessful()) {
                        successfulReviews++;
                    }

                } catch (Exception fileException) {

                    System.err.println(
                            "GitHub file review failed: "
                                    + fileException.getClass().getSimpleName());

                    filesProcessed++;

                    Map<String, Object> fileResult = new LinkedHashMap<>();

                    fileResult.put("file", path);
                    fileResult.put("language", language);
                    fileResult.put("status", "FAILED");

                    fileResult.put(
                            "message",
                            "This file could not be reviewed.");

                    fileReviews.add(fileResult);
                }
            }

            if (fileReviews.isEmpty()) {
                return error(
                        HttpStatus.BAD_GATEWAY,
                        "Could not retrieve source files for review.");
            }

            // 6. Return repository review summary.
            Map<String, Object> response = new LinkedHashMap<>();

            response.put(
                    "message",
                    "GitHub repository review completed.");

            response.put("repository", fullName);
            response.put("branch", branch);
            response.put("filesProcessed", filesProcessed);
            response.put("successfulReviews", successfulReviews);
            response.put("failedReviews", filesProcessed - successfulReviews);
            response.put("fileReviews", fileReviews);

            return ResponseEntity.ok(response);

        } catch (RestClientResponseException exception) {

            int status = exception.getStatusCode().value();

            System.err.println(
                    "GitHub review failed at "
                            + stage
                            + ": HTTP "
                            + status);

            return error(
                    HttpStatus.BAD_GATEWAY,
                    "GitHub request failed at "
                            + stage
                            + " (HTTP "
                            + status
                            + ").");

        } catch (Exception exception) {

            System.err.println(
                    "GitHub review failed at "
                            + stage
                            + ": "
                            + exception.getClass().getSimpleName());

            return error(
                    HttpStatus.BAD_GATEWAY,
                    "Repository review failed. Check repository access and try again.");
        }
    }

    private String getLanguage(String path) {

        String lowerPath = path.toLowerCase(Locale.ROOT);

        for (Map.Entry<String, String> entry : LANGUAGE_EXTENSIONS.entrySet()) {

            if (lowerPath.endsWith(entry.getKey())) {
                return entry.getValue();
            }
        }

        return null;
    }

    private boolean isIgnoredPath(String path) {

        String[] segments = path.split("/");

        for (String segment : segments) {

            if (IGNORED_DIRECTORIES.contains(
                    segment.toLowerCase(Locale.ROOT))) {

                return true;
            }
        }

        return false;
    }

    // Fetch raw JSON and parse explicitly to avoid
    // HTTP message conversion problems.

    private JsonNode githubGet(
            String url,
            String token) throws java.io.IOException {

        String body = restClient.get()
                .uri(java.net.URI.create(url))
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + token)
                .retrieve()
                .body(String.class);

        if (body == null || body.isBlank()) {
            throw new java.io.IOException(
                    "Empty GitHub response");
        }

        JsonNode result = objectMapper.readTree(body);

        if (result == null || !result.isObject()) {
            throw new java.io.IOException(
                    "Invalid GitHub response");
        }

        return result;
    }

    private String encodePath(String value) {

        return java.net.URLEncoder.encode(
                value,
                StandardCharsets.UTF_8).replace("+", "%20");
    }

    private ResponseEntity<Map<String, String>> error(
            HttpStatus status,
            String message) {

        return ResponseEntity.status(status)
                .body(Map.of("message", message));
    }
}