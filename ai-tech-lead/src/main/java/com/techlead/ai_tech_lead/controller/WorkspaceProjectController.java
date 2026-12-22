
package com.techlead.ai_tech_lead.controller;

import com.techlead.ai_tech_lead.model.WorkspaceProject;
import com.techlead.ai_tech_lead.repository.WorkspaceProjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class WorkspaceProjectController {

    private final WorkspaceProjectRepository projectRepository;

    public WorkspaceProjectController(
            WorkspaceProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @PostMapping("/create")
    public ResponseEntity<WorkspaceProject> createProject(
            @RequestBody WorkspaceProject project,
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof String userId)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // Always use the authenticated user's ID, not the request body.
        project.setUserId(userId);

        WorkspaceProject savedProject = projectRepository.save(project);

        return ResponseEntity.status(HttpStatus.CREATED).body(savedProject);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<WorkspaceProject>> getUserProjects(
            @PathVariable String userId,
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof String authenticatedUserId)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // Users can access only their own projects.
        if (!authenticatedUserId.equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        List<WorkspaceProject> projects =
                projectRepository.findByUserId(authenticatedUserId);

        return ResponseEntity.ok(projects);
    }
}
