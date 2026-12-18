package com.sample.controllers;

import com.sample.dto.EnrollmentDto;
import com.sample.dto.LearningPathDto;
import com.sample.dto.LearningPathRequest;
import com.sample.entity.User;
import com.sample.service.CurrentUserService;
import com.sample.service.EnrollmentService;
import com.sample.service.LearningPathService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/learning-paths")
public class LearningPathController {

    private final LearningPathService pathService;
    private final EnrollmentService enrollmentService;
    private final CurrentUserService currentUserService;

    public LearningPathController(LearningPathService pathService,
                                  EnrollmentService enrollmentService,
                                  CurrentUserService currentUserService) {
        this.pathService = pathService;
        this.enrollmentService = enrollmentService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public ResponseEntity<Page<LearningPathDto>> listPaths(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String topic,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        User currentUser = currentUserService.getOptionalCurrentUser().orElse(null);
        return ResponseEntity.ok(pathService.searchPaths(q, language, level, topic, page, size, currentUser));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('CONTRIBUTOR', 'ADMIN')")
    public ResponseEntity<Page<LearningPathDto>> myPaths(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        User creator = currentUserService.getCurrentUser();
        return ResponseEntity.ok(pathService.getMyPaths(creator, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LearningPathDto> getPath(@PathVariable Long id) {
        User currentUser = currentUserService.getOptionalCurrentUser().orElse(null);
        return ResponseEntity.ok(pathService.getPathById(id, currentUser));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CONTRIBUTOR', 'ADMIN')")
    public ResponseEntity<LearningPathDto> createPath(@Valid @RequestBody LearningPathRequest request) {
        User creator = currentUserService.getCurrentUser();
        return new ResponseEntity<>(pathService.createPath(creator, request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CONTRIBUTOR', 'ADMIN')")
    public ResponseEntity<LearningPathDto> updatePath(@PathVariable Long id,
                                                      @Valid @RequestBody LearningPathRequest request) {
        User actor = currentUserService.getCurrentUser();
        return ResponseEntity.ok(pathService.updatePath(actor, id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('CONTRIBUTOR', 'ADMIN')")
    public ResponseEntity<Void> deletePath(@PathVariable Long id) {
        User actor = currentUserService.getCurrentUser();
        pathService.deletePath(actor, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/enroll")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<EnrollmentDto> enroll(@PathVariable Long id) {
        User learner = currentUserService.getCurrentUser();
        return new ResponseEntity<>(enrollmentService.enroll(learner, id), HttpStatus.CREATED);
    }
}
