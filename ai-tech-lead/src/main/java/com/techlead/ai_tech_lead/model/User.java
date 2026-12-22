package com.techlead.ai_tech_lead.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.ToString;

@Data
@Document(collection = "users")
public class User {

    @Id
    private String id;

    @Indexed(unique = true)
    private String email;

    @JsonIgnore
    @ToString.Exclude
    private String password;
    private String fullName;

    // GitHub integration
    @JsonIgnore
    @ToString.Exclude
    private String gitHubToken;

    private String gitHubUsername;

    // One-time OAuth state validation
    @JsonIgnore
    @ToString.Exclude
    private String gitHubOAuthState;

    @JsonIgnore
    private LocalDateTime gitHubOAuthStateExpiresAt;

    private LocalDateTime createdAt = LocalDateTime.now();
}