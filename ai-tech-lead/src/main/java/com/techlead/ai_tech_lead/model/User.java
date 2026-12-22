package com.techlead.ai_tech_lead.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Document(collection = "users")
public class User {

    @Id
    private String id;

    @Indexed(unique = true)
    private String email;

    private String password;
    private String fullName;

    // GitHub integration
    private String gitHubToken;
    private String gitHubUsername;

    // One-time OAuth state validation
    private String gitHubOAuthState;
    private LocalDateTime gitHubOAuthStateExpiresAt;

    private LocalDateTime createdAt = LocalDateTime.now();
}