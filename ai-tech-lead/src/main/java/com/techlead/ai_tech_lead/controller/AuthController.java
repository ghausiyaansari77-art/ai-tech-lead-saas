package com.techlead.ai_tech_lead.controller;

import com.techlead.ai_tech_lead.service.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.techlead.ai_tech_lead.model.User;
import com.techlead.ai_tech_lead.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*") // Critical bridge linking isolated React authentication hooks
public class AuthController {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;

    // 🚀 1. SIGN UP ENDPOINT: Registers a secure user record profile layout matrix
    @PostMapping("/signup")
public ResponseEntity<?> registerUser(@RequestBody Map<String, String> signupPayload) {

    User user = new User();
    user.setEmail(signupPayload.get("email"));
    user.setPassword(signupPayload.get("password"));
    user.setFullName(signupPayload.get("fullName"));
        Map<String, String> response = new HashMap<>();
                if (user == null || user.getEmail() == null || user.getEmail().isBlank()
                || user.getPassword() == null || user.getPassword().length() < 6) {
            response.put("error", "Valid email and password (min 6 chars) are required.");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }
        user.setEmail(user.getEmail().trim().toLowerCase());

        
        // Data level lookup validation: Prevent duplicate account creations
        Optional<User> existingUser = userRepository.findByEmail(user.getEmail());
        if (existingUser.isPresent()) {
            response.put("error", "Security Guard Triggered: Email profile already registered inside system tables.");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        // Save the dynamic entity blueprint directly into cloud collections cluster
        user.setPassword(passwordEncoder.encode(user.getPassword()));
       User savedUser = userRepository.save(user);

       Map<String, Object> safeUser = new HashMap<>();

        String token = jwtService.generateToken(
        savedUser.getId(),
        savedUser.getEmail()
);

        safeUser.put("id", savedUser.getId());
        safeUser.put("email", savedUser.getEmail());
        safeUser.put("fullName", savedUser.getFullName());
        safeUser.put("token", token);

        return ResponseEntity.status(HttpStatus.CREATED).body(safeUser);
    }

    // 🚀 2. LOGIN ENDPOINT: Validates credential parameters tokens against active database layers
    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@RequestBody Map<String, String> loginPayload) {
        Map<String, String> response = new HashMap<>();
        String email = loginPayload.get("email");
        String password = loginPayload.get("password");
            if (email == null || email.isBlank() || password == null || password.isBlank()) {
            response.put("error", "Email and password are required.");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }
        email = email.trim().toLowerCase();


        Optional<User> userOpt = userRepository.findByEmail(email);
        
       if (userOpt.isPresent()) {
    User user = userOpt.get();

    boolean passwordMatches;

    if (user.getPassword() != null &&
            user.getPassword().startsWith("$2a$")) {

        passwordMatches = passwordEncoder.matches(
                password,
                user.getPassword()
        );

    } else {
        // Legacy plaintext password migration
        passwordMatches = password.equals(user.getPassword());

        if (passwordMatches) {
            user.setPassword(passwordEncoder.encode(password));
            userRepository.save(user);
        }
    }

      if (passwordMatches) {
    Map<String, Object> safeUser = new HashMap<>();

    String token = jwtService.generateToken(
            user.getId(),
            user.getEmail()
    );

    safeUser.put("id", user.getId());
    safeUser.put("email", user.getEmail());
    safeUser.put("fullName", user.getFullName());
    safeUser.put("token", token);

    return ResponseEntity.ok(safeUser);

    }
}

        response.put("error", "Authentication Mismatch: Credentials verification failed against active indices.");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

}
    

