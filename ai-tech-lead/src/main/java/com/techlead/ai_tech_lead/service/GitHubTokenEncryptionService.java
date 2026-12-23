package com.techlead.ai_tech_lead.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class GitHubTokenEncryptionService {

    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH = 128;
    private static final String PREFIX = "enc:v1:";

    private final SecretKeySpec secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public GitHubTokenEncryptionService(
            @Value("${github.token.encryption-key}") String key) {

        byte[] decodedKey = Base64.getDecoder().decode(key.trim());

        if (decodedKey.length != 32) {
            throw new IllegalArgumentException(
                    "GitHub encryption key must contain 32 bytes.");
        }

        this.secretKey = new SecretKeySpec(decodedKey, "AES");
    }

    public String encrypt(String token) {

        if (token == null || token.isBlank()) {
            return token;
        }

        try {
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");

            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    secretKey,
                    new GCMParameterSpec(TAG_LENGTH, iv));

            byte[] encrypted = cipher.doFinal(
                    token.getBytes(StandardCharsets.UTF_8));

            byte[] combined = ByteBuffer
                    .allocate(iv.length + encrypted.length)
                    .put(iv)
                    .put(encrypted)
                    .array();

            return PREFIX + Base64.getEncoder()
                    .encodeToString(combined);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "GitHub token encryption failed.");
        }
    }

    public String decrypt(String token) {

        if (token == null || token.isBlank()) {
            return token;
        }

        if (!token.startsWith(PREFIX)) {
            throw new IllegalStateException(
                    "Legacy GitHub token. Please reconnect GitHub.");
        }

        try {
            byte[] combined = Base64.getDecoder()
                    .decode(token.substring(PREFIX.length()));

            ByteBuffer buffer = ByteBuffer.wrap(combined);

            byte[] iv = new byte[IV_LENGTH];
            buffer.get(iv);

            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    secretKey,
                    new GCMParameterSpec(TAG_LENGTH, iv));

            return new String(
                    cipher.doFinal(encrypted),
                    StandardCharsets.UTF_8);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "GitHub token decryption failed.");
        }
    }
}