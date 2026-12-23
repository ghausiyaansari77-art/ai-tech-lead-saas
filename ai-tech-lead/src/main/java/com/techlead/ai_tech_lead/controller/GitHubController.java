package com.techlead.ai_tech_lead.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.techlead.ai_tech_lead.model.User;
import com.techlead.ai_tech_lead.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Map;
import com.techlead.ai_tech_lead.service.GitHubTokenEncryptionService;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@RestController
@RequestMapping("/api/github")
public class GitHubController {

        private final UserRepository userRepository;
        private final MongoTemplate mongoTemplate;
        private final GitHubTokenEncryptionService tokenEncryptionService;
        private final RestClient restClient;
        private final SecureRandom secureRandom = new SecureRandom();
        private final ObjectMapper objectMapper = new ObjectMapper();

        @Value("${github.client-id}")
        private String clientId;

        @Value("${github.client-secret}")
        private String clientSecret;

        @Value("${github.redirect-uri}")
        private String redirectUri;

        @Value("${app.frontend-url}")
        private String frontendUrl;

        public GitHubController(
                        UserRepository userRepository,
                        GitHubTokenEncryptionService tokenEncryptionService,
                        MongoTemplate mongoTemplate) {

                this.userRepository = userRepository;
                this.tokenEncryptionService = tokenEncryptionService;
                this.mongoTemplate = mongoTemplate;
                this.restClient = RestClient.builder()
                                .defaultHeader(
                                                "Accept",
                                                "application/vnd.github+json")
                                .defaultHeader(
                                                "X-GitHub-Api-Version",
                                                "2022-11-28")
                                .build();
        }

        // 1. Generate GitHub OAuth authorization URL
        @GetMapping("/connect-url")
        public ResponseEntity<?> getConnectUrl(
                        Authentication authentication) {

                String userId = authentication.getPrincipal().toString();

                User user = userRepository.findById(userId)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                byte[] randomBytes = new byte[32];
                secureRandom.nextBytes(randomBytes);

                String state = Base64.getUrlEncoder()
                                .withoutPadding()
                                .encodeToString(randomBytes);

                user.setGitHubOAuthState(state);

                user.setGitHubOAuthStateExpiresAt(
                                LocalDateTime.now().plusMinutes(10));

                userRepository.save(user);

                String authorizationUrl = UriComponentsBuilder
                                .fromUriString(
                                                "https://github.com/login/oauth/authorize")
                                .queryParam("client_id", "{clientId}")
                                .queryParam("redirect_uri", "{redirectUri}")
                               // .queryParam("scope", "{scope}")
                                .queryParam("state", "{state}")
                                .encode()
                                .buildAndExpand(Map.of(
                                                "clientId", clientId.trim(),
                                                "redirectUri", redirectUri.trim(),
                                               // "scope", "repo read:user",
                                                "state", state))
                                .toUriString();

                return ResponseEntity.ok(
                                Map.of("authorizationUrl", authorizationUrl));
        }

        // 2. GitHub OAuth callback
        @GetMapping("/callback")
        public ResponseEntity<Void> githubCallback(
                        @RequestParam(required = false) String code,
                        @RequestParam(required = false) String state,
                        @RequestParam(required = false) String error) {

                if (error != null || code == null || state == null) {
                        return redirectToFrontend("github=error");
                }

                // Atomically validate and consume OAuth state
                Query stateQuery = new Query(
                                Criteria.where("gitHubOAuthState").is(state)
                                                .and("gitHubOAuthStateExpiresAt")
                                                .gt(LocalDateTime.now()));

                Update consumeState = new Update()
                                .unset("gitHubOAuthState")
                                .unset("gitHubOAuthStateExpiresAt");

                User user = mongoTemplate.findAndModify(
                                stateQuery,
                                consumeState,
                                FindAndModifyOptions.options().returnNew(true),
                                User.class);

                if (user == null) {
                        return redirectToFrontend("github=invalid_state");
                }

                String currentStage = "TOKEN_EXCHANGE";

                try {

                        // Form-encoded token request
                        MultiValueMap<String, String> tokenRequest = new LinkedMultiValueMap<>();

                        tokenRequest.add("client_id", clientId.trim());

                        tokenRequest.add(
                                        "client_secret",
                                        clientSecret.trim());

                        tokenRequest.add("code", code);

                        tokenRequest.add(
                                        "redirect_uri",
                                        redirectUri.trim());

                        // Receive raw response instead of direct JsonNode mapping
                        String tokenResponseBody = restClient.post()
                                        .uri(
                                                        "https://github.com/login/oauth/access_token")
                                        .header(
                                                        HttpHeaders.ACCEPT,
                                                        MediaType.APPLICATION_JSON_VALUE)
                                        .contentType(
                                                        MediaType.APPLICATION_FORM_URLENCODED)
                                        .body(tokenRequest)
                                        .retrieve()
                                        .body(String.class);

                        currentStage = "TOKEN_RESPONSE_PARSING";

                        if (tokenResponseBody == null ||
                                        tokenResponseBody.isBlank()) {

                                System.err.println(
                                                "GitHub OAuth returned an empty token response");

                                return redirectToFrontend("github=token_error");
                        }

                        // Manually parse JSON response
                        JsonNode tokenResponse = objectMapper.readTree(tokenResponseBody);

                        if (tokenResponse == null ||
                                        tokenResponse.hasNonNull("error") ||
                                        !tokenResponse.hasNonNull("access_token")) {

                                System.err.println(
                                                "GitHub OAuth token exchange rejected");

                                return redirectToFrontend("github=token_error");
                        }

                        String accessToken = tokenResponse
                                        .get("access_token")
                                        .asText();

                        if (accessToken.isBlank()) {
                                return redirectToFrontend("github=token_error");
                        }

                        // Fetch GitHub user profile
                        currentStage = "PROFILE_REQUEST";

                        String githubUserBody = restClient.get()
                                        .uri("https://api.github.com/user")
                                        .header(
                                                        HttpHeaders.AUTHORIZATION,
                                                        "Bearer " + accessToken)
                                        .retrieve()
                                        .body(String.class);

                        currentStage = "PROFILE_RESPONSE_PARSING";

                        if (githubUserBody == null ||
                                        githubUserBody.isBlank()) {

                                return redirectToFrontend("github=profile_error");
                        }

                        JsonNode githubUser = objectMapper.readTree(githubUserBody);

                        if (githubUser == null ||
                                        !githubUser.hasNonNull("login") ||
                                        githubUser.get("login").asText().isBlank()) {

                                return redirectToFrontend("github=profile_error");
                        }

                        // Save GitHub connection
                        currentStage = "DATABASE_SAVE";

                        mongoTemplate.updateFirst(
                                        new Query(Criteria.where("id").is(user.getId())),
                                        new Update()
                                                        .set("gitHubToken",
                                                                        tokenEncryptionService.encrypt(accessToken))
                                                        .set("gitHubUsername",
                                                                        githubUser.get("login").asText()),
                                        User.class);

                        System.out.println(
                                        "GitHub OAuth connection successful");

                        return redirectToFrontend("github=connected");

                } catch (Exception exception) {

                        // Safe logging without exposing credentials or tokens
                        System.err.println(
                                        "GitHub OAuth callback failed at stage: "
                                                        + currentStage
                                                        + " | Exception: "
                                                        + exception.getClass().getSimpleName());

                        return redirectToFrontend("github=error");
                }
        }

        // 3. Check GitHub connection status
        @GetMapping("/status")
        public ResponseEntity<?> getStatus(
                        Authentication authentication) {

                String userId = authentication.getPrincipal().toString();

                User user = userRepository.findById(userId)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                boolean connected = user.getGitHubToken() != null &&
                                !user.getGitHubToken().isBlank();

                return ResponseEntity.ok(Map.of(
                                "connected", connected,
                                "username",
                                connected && user.getGitHubUsername() != null
                                                ? user.getGitHubUsername()
                                                : ""));
        }

        // 4. Fetch authenticated user's repositories
        @GetMapping("/repositories")
        public ResponseEntity<?> getRepositories(
                        Authentication authentication) {

                String userId = authentication.getPrincipal().toString();

                User user = userRepository.findById(userId)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                if (user.getGitHubToken() == null ||
                                user.getGitHubToken().isBlank()) {

                        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                        .body(Map.of(
                                                        "message",
                                                        "GitHub account is not connected"));
                }

                try {

                        String repositoriesBody = restClient.get()
                                        .uri(
                                                        "https://api.github.com/user/repos"
                                                                        + "?per_page=100"
                                                                        + "&sort=updated"
                                                                        + "&affiliation=owner,collaborator,"
                                                                        + "organization_member")
                                        .header(
                                                        HttpHeaders.AUTHORIZATION,
                                                        "Bearer " + tokenEncryptionService
                                                                        .decrypt(user.getGitHubToken()))
                                        .retrieve()
                                        .body(String.class);

                        if (repositoriesBody == null ||
                                        repositoriesBody.isBlank()) {

                                return ResponseEntity
                                                .status(HttpStatus.BAD_GATEWAY)
                                                .body(Map.of(
                                                                "message",
                                                                "GitHub returned an empty response"));
                        }

                        JsonNode repositories = objectMapper.readTree(repositoriesBody);

                        if (repositories == null ||
                                        !repositories.isArray()) {

                                return ResponseEntity
                                                .status(HttpStatus.BAD_GATEWAY)
                                                .body(Map.of(
                                                                "message",
                                                                "Invalid GitHub repository response"));
                        }

                        return ResponseEntity.ok(
                                        objectMapper.convertValue(repositories, java.util.List.class));

                } catch (Exception exception) {

                        System.err.println(
                                        "GitHub repository fetch failed: "
                                                        + exception.getClass().getSimpleName());

                        return ResponseEntity
                                        .status(HttpStatus.BAD_GATEWAY)
                                        .body(Map.of(
                                                        "message",
                                                        "Unable to fetch GitHub repositories. "
                                                                        + "Please reconnect GitHub."));
                }
        }

        // 5. Disconnect GitHub account
        @DeleteMapping("/disconnect")
        public ResponseEntity<?> disconnect(
                        Authentication authentication) {

                String userId = authentication.getPrincipal().toString();

                User user = userRepository.findById(userId)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                user.setGitHubToken(null);
                user.setGitHubUsername(null);
                user.setGitHubOAuthState(null);
                user.setGitHubOAuthStateExpiresAt(null);

                userRepository.save(user);

                return ResponseEntity.ok(
                                Map.of(
                                                "message",
                                                "GitHub account disconnected"));
        }

        // Redirect back to frontend
        private ResponseEntity<Void> redirectToFrontend(String query) {

                URI redirect = URI.create(
                                frontendUrl + "/?" + query);

                return ResponseEntity.status(HttpStatus.FOUND)
                                .location(redirect)
                                .build();
        }
}