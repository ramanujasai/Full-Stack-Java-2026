package com.sample.service;

import com.sample.dto.ChecklistDto;
import com.sample.dto.ResourceDto;
import com.sample.dto.ReviewSubmissionRequest;
import com.sample.entity.*;
import com.sample.exception.ApiException;
import com.sample.repos.AccessibilityReviewRepository;
import com.sample.repos.BookmarkRepository;
import com.sample.repos.LearningResourceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private LearningResourceRepository resourceRepository;
    @Mock
    private AccessibilityReviewRepository reviewRepository;
    @Mock
    private BookmarkRepository bookmarkRepository;
    @Mock
    private NotificationService notificationService;

    private ReviewService reviewService;
    private User reviewer;
    private User contributor;
    private LearningResource submittedResource;

    @BeforeEach
    void setUp() {
        ResourceService resourceService = new ResourceService(resourceRepository, bookmarkRepository, reviewRepository);
        reviewService = new ReviewService(resourceRepository, reviewRepository, resourceService, notificationService);

        reviewer = User.builder().id(2).name("Maya").email("maya@openpath.edu").role(Role.REVIEWER).build();
        contributor = User.builder().id(3).name("Arjun").email("arjun@openpath.edu").role(Role.CONTRIBUTOR).build();
        submittedResource = LearningResource.builder()
                .id(10L)
                .title("Accessible React Guide")
                .topic("React")
                .language("en")
                .level(ResourceLevel.BEGINNER)
                .format(ResourceFormat.ARTICLE)
                .durationMinutes(20)
                .url("https://react.dev")
                .status(ResourceStatus.SUBMITTED)
                .createdBy(contributor)
                .build();
    }

    @Test
    void approveRequiresAllFiveChecklistItems() {
        when(resourceRepository.findById(10L)).thenReturn(Optional.of(submittedResource));
        ChecklistDto incomplete = new ChecklistDto(true, true, false, true, true);
        ReviewSubmissionRequest req = new ReviewSubmissionRequest("APPROVED", incomplete, "Looks good");

        ApiException ex = assertThrows(ApiException.class, () -> reviewService.submitReview(reviewer, 10L, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void approveVerifiesResourceAndNotifiesContributor() {
        when(resourceRepository.findById(10L)).thenReturn(Optional.of(submittedResource));
        when(resourceRepository.save(any(LearningResource.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewRepository.save(any(AccessibilityReview.class))).thenAnswer(inv -> {
            AccessibilityReview rev = inv.getArgument(0);
            rev.setId(99L);
            return rev;
        });

        ChecklistDto full = new ChecklistDto(true, true, true, true, true);
        ResourceDto result = reviewService.submitReview(reviewer, 10L,
                new ReviewSubmissionRequest("APPROVED", full, "Verified"));

        assertEquals("APPROVED", result.getStatus());
        assertTrue(result.isAccessibilityVerified());
        verify(notificationService).notify(eq(contributor), anyString(), anyString(), eq("REVIEW_APPROVED"));
    }

    @Test
    void requestChangesRequiresComments() {
        when(resourceRepository.findById(10L)).thenReturn(Optional.of(submittedResource));
        ReviewSubmissionRequest req = new ReviewSubmissionRequest("CHANGES_REQUESTED", new ChecklistDto(), "   ");

        ApiException ex = assertThrows(ApiException.class, () -> reviewService.submitReview(reviewer, 10L, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }
}
