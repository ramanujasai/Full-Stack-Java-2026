package com.sample.controllers;

import com.sample.dto.EnrollmentDto;
import com.sample.dto.ProgressUpdateRequest;
import com.sample.entity.User;
import com.sample.service.CurrentUserService;
import com.sample.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/enrollments")
@PreAuthorize("isAuthenticated()")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final CurrentUserService currentUserService;

    public EnrollmentController(EnrollmentService enrollmentService, CurrentUserService currentUserService) {
        this.enrollmentService = enrollmentService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/me")
    public ResponseEntity<List<EnrollmentDto>> getMyEnrollments() {
        User learner = currentUserService.getCurrentUser();
        return ResponseEntity.ok(enrollmentService.getMyEnrollments(learner));
    }

    @PatchMapping("/{enrollmentId}/progress/{pathItemId}")
    public ResponseEntity<EnrollmentDto> updateProgress(
            @PathVariable Long enrollmentId,
            @PathVariable Long pathItemId,
            @Valid @RequestBody ProgressUpdateRequest request) {
        User learner = currentUserService.getCurrentUser();
        return ResponseEntity.ok(enrollmentService.updateProgress(learner, enrollmentId, pathItemId, request));
    }
}
