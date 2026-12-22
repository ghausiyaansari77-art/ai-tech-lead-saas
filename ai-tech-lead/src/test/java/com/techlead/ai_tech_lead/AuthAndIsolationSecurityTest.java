package com.techlead.ai_tech_lead;

import com.techlead.ai_tech_lead.controller.WorkspaceProjectController;
import com.techlead.ai_tech_lead.model.WorkspaceProject;
import com.techlead.ai_tech_lead.repository.WorkspaceProjectRepository;
import com.techlead.ai_tech_lead.service.JwtService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AuthAndIsolationSecurityTest {

    @Test
    void twoAccountsReceiveDistinctNonOverlappingJwts() {
        JwtService jwtService = new JwtService();
        org.springframework.test.util.ReflectionTestUtils.setField(
                jwtService, "jwtSecret", "super-secret-jwt-key-for-testing-32-bytes-minimum!");
        org.springframework.test.util.ReflectionTestUtils.setField(
                jwtService, "jwtExpirationMs", 3600000L);

        String tokenA = jwtService.generateToken("user-A-101", "alice@techlead.io");
        String tokenB = jwtService.generateToken("user-B-202", "bob@techlead.io");

        assertNotEquals(tokenA, tokenB);
        assertEquals("user-A-101", jwtService.extractUserId(tokenA));
        assertEquals("user-B-202", jwtService.extractUserId(tokenB));
        assertTrue(jwtService.isTokenValid(tokenA));
        assertTrue(jwtService.isTokenValid(tokenB));
    }

    @Test
    void accountBCannotAccessAccountAProjects() {
        WorkspaceProjectRepository repo = Mockito.mock(WorkspaceProjectRepository.class);
        WorkspaceProjectController controller = new WorkspaceProjectController(repo);

        Authentication authB = new UsernamePasswordAuthenticationToken(
                "user-B-202", null, AuthorityUtils.NO_AUTHORITIES);

        ResponseEntity<List<WorkspaceProject>> response =
                controller.getUserProjects("user-A-101", authB);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }
}
