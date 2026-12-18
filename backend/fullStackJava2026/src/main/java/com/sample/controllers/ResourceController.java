package com.sample.controllers;

import com.sample.dto.BookmarkDto;
import com.sample.dto.ResourceDto;
import com.sample.dto.ResourceRequest;
import com.sample.dto.ReviewSubmissionRequest;
import com.sample.entity.User;
import com.sample.service.BookmarkService;
import com.sample.service.CurrentUserService;
import com.sample.service.ResourceService;
import com.sample.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {

    private final ResourceService resourceService;
    private final ReviewService reviewService;
    private final BookmarkService bookmarkService;
    private final CurrentUserService currentUserService;

    public ResourceController(ResourceService resourceService,
                              ReviewService reviewService,
                              BookmarkService bookmarkService,
                              CurrentUserService currentUserService) {
        this.resourceService = resourceService;
        this.reviewService = reviewService;
        this.bookmarkService = bookmarkService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public ResponseEntity<Page<ResourceDto>> listResources(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String format,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) Boolean lowBandwidth,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        User currentUser = currentUserService.getOptionalCurrentUser().orElse(null);
        return ResponseEntity.ok(resourceService.searchResources(
                q, language, level, format, topic, lowBandwidth, status, page, size, currentUser));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('CONTRIBUTOR', 'ADMIN')")
    public ResponseEntity<Page<ResourceDto>> myResources(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        User contributor = currentUserService.getCurrentUser();
        return ResponseEntity.ok(resourceService.getMyResources(contributor, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResourceDto> getResource(@PathVariable Long id) {
        User currentUser = currentUserService.getOptionalCurrentUser().orElse(null);
        return ResponseEntity.ok(resourceService.getResourceById(id, currentUser));
    }

    @PostMapping("/{id}/view")
    public ResponseEntity<ResourceDto> recordView(@PathVariable Long id) {
        return ResponseEntity.ok(resourceService.incrementView(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CONTRIBUTOR', 'ADMIN')")
    public ResponseEntity<ResourceDto> createResource(@Valid @RequestBody ResourceRequest request) {
        User contributor = currentUserService.getCurrentUser();
        return new ResponseEntity<>(resourceService.createResource(contributor, request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CONTRIBUTOR', 'ADMIN')")
    public ResponseEntity<ResourceDto> updateResource(@PathVariable Long id,
                                                      @Valid @RequestBody ResourceRequest request) {
        User actor = currentUserService.getCurrentUser();
        return ResponseEntity.ok(resourceService.updateResource(actor, id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('CONTRIBUTOR', 'ADMIN')")
    public ResponseEntity<Void> deleteResource(@PathVariable Long id) {
        User actor = currentUserService.getCurrentUser();
        resourceService.deleteResource(actor, id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('REVIEWER', 'ADMIN')")
    public ResponseEntity<ResourceDto> reviewResource(@PathVariable Long id,
                                                      @Valid @RequestBody ReviewSubmissionRequest request) {
        User reviewer = currentUserService.getCurrentUser();
        return ResponseEntity.ok(reviewService.submitReview(reviewer, id, request));
    }

    @PostMapping("/{id}/bookmarks")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<BookmarkDto> bookmarkResource(@PathVariable Long id) {
        User user = currentUserService.getCurrentUser();
        return new ResponseEntity<>(bookmarkService.addBookmark(user, id), HttpStatus.CREATED);
    }

    @DeleteMapping("/{id}/bookmarks")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> removeBookmark(@PathVariable Long id) {
        User user = currentUserService.getCurrentUser();
        bookmarkService.removeBookmark(user, id);
        return ResponseEntity.noContent().build();
    }
}
