package com.sample.controllers;

import com.sample.dto.ResourceDto;
import com.sample.dto.ReviewDto;
import com.sample.entity.User;
import com.sample.service.CurrentUserService;
import com.sample.service.ReviewService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
@PreAuthorize("hasAnyRole('REVIEWER', 'ADMIN')")
public class ReviewController {

    private final ReviewService reviewService;
    private final CurrentUserService currentUserService;

    public ReviewController(ReviewService reviewService, CurrentUserService currentUserService) {
        this.reviewService = reviewService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/queue")
    public ResponseEntity<Page<ResourceDto>> getQueue(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(reviewService.getReviewQueue(page, size));
    }

    @GetMapping("/history")
    public ResponseEntity<Page<ReviewDto>> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        User reviewer = currentUserService.getCurrentUser();
        return ResponseEntity.ok(reviewService.getReviewerHistory(reviewer, page, size));
    }
}
