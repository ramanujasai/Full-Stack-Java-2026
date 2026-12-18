package com.sample.controllers;

import com.sample.dto.ResourceDto;
import com.sample.entity.User;
import com.sample.service.CurrentUserService;
import com.sample.service.RecommendationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
@PreAuthorize("isAuthenticated()")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final CurrentUserService currentUserService;

    public RecommendationController(RecommendationService recommendationService, CurrentUserService currentUserService) {
        this.recommendationService = recommendationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/me")
    public ResponseEntity<List<ResourceDto>> getMyRecommendations() {
        User user = currentUserService.getCurrentUser();
        return ResponseEntity.ok(recommendationService.getRecommendations(user));
    }
}
