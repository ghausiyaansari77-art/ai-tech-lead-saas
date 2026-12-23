package com.techlead.ai_tech_lead.service;

import org.junit.jupiter.api.Test;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class GitHubTokenEncryptionServiceTest {

    private final String testKey =
            Base64.getEncoder().encodeToString(new byte[32]);

    private final GitHubTokenEncryptionService service =
            new GitHubTokenEncryptionService(testKey);

    @Test
    void shouldEncryptAndDecryptToken() {
        String token = "sample-test-token";

        String encrypted = service.encrypt(token);

        assertTrue(encrypted.startsWith("enc:v1:"));
        assertNotEquals(token, encrypted);
        assertEquals(token, service.decrypt(encrypted));
    }

    @Test
    void shouldGenerateDifferentCiphertextForSameToken() {
        String token = "sample-test-token";

        assertNotEquals(
                service.encrypt(token),
                service.encrypt(token));
    }

    @Test
    void shouldRejectLegacyPlaintextToken() {
        assertThrows(
                IllegalStateException.class,
                () -> service.decrypt("legacy-test-token"));
    }

    @Test
    void shouldRejectTamperedCiphertext() {
        String encrypted = service.encrypt("sample-test-token");

        byte[] bytes = Base64.getDecoder()
                .decode(encrypted.substring("enc:v1:".length()));

        bytes[bytes.length - 1] ^= 1;

        String tampered = "enc:v1:"
                + Base64.getEncoder().encodeToString(bytes);

        assertThrows(
                IllegalStateException.class,
                () -> service.decrypt(tampered));
    }

    @Test
    void shouldRejectInvalidEncryptionKey() {
        String invalidKey = Base64.getEncoder()
                .encodeToString(new byte[16]);

        assertThrows(
                IllegalArgumentException.class,
                () -> new GitHubTokenEncryptionService(invalidKey));
    }
}