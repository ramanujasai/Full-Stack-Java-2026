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

import java.util.List;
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
    private LearningResource pendingResource;

    @BeforeEach
    void setUp() {
        ResourceService resourceService = new ResourceService(resourceRepository, bookmarkRepository, reviewRepository);
        reviewService = new ReviewService(resourceRepository, reviewRepository, resourceService, notificationService);

        reviewer = User.builder().id(2).name("Maya").email("maya@openpath.edu").role(Role.REVIEWER).build();
        contributor = User.builder().id(3).name("Arjun").email("arjun@openpath.edu").role(Role.CONTRIBUTOR).build();

        pendingResource = LearningResource.builder()
                .id(10L)
                .title("Accessible React Guide")
                .topic("React")
                .level(ResourceLevel.BEGINNER)
                .durationMinutes(20)
                .status(ResourceStatus.PENDING_REVIEW)
                .createdBy(contributor)
                .build();
        pendingResource.addVariant(ResourceLanguageVariant.builder()
                .id(100L)
                .languageCode("en")
                .url("https://react.dev")
                .fileSizeMb(1.2)
                .format(ResourceFormat.ARTICLE)
                .lowBandwidth(true)
                .build());
        pendingResource.addVariant(ResourceLanguageVariant.builder()
                .id(101L)
                .languageCode("te")
                .url("https://react.dev/te")
                .fileSizeMb(15.0)
                .format(ResourceFormat.VIDEO)
                .lowBandwidth(false)
                .build());
    }

    @Test
    void approveRequiresAllFiveChecklistItems() {
        when(resourceRepository.findDetailedById(10L)).thenReturn(Optional.of(pendingResource));
        ChecklistDto incomplete = new ChecklistDto(true, true, false, true, true);
        ReviewSubmissionRequest req = new ReviewSubmissionRequest("APPROVED", incomplete, "Looks good");

        ApiException ex = assertThrows(ApiException.class, () -> reviewService.submitReview(reviewer, 10L, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void approveVerifiesWholeResourceAndAllVariantsAndNotifiesContributor() {
        when(resourceRepository.findDetailedById(10L)).thenReturn(Optional.of(pendingResource));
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
        assertEquals(2, result.getVariants().size());
        verify(notificationService).notify(eq(contributor), anyString(), anyString(), eq("REVIEW_APPROVED"));
    }

    @Test
    void rejectRequiresCommentsAndUpdatesResourceStatus() {
        when(resourceRepository.findDetailedById(10L)).thenReturn(Optional.of(pendingResource));
        ReviewSubmissionRequest missingComments = new ReviewSubmissionRequest("REJECTED", new ChecklistDto(), "   ");

        ApiException ex = assertThrows(ApiException.class, () -> reviewService.submitReview(reviewer, 10L, missingComments));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());

        when(resourceRepository.save(any(LearningResource.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewRepository.save(any(AccessibilityReview.class))).thenAnswer(inv -> {
            AccessibilityReview rev = inv.getArgument(0);
            rev.setId(100L);
            return rev;
        });

        ResourceDto rejected = reviewService.submitReview(reviewer, 10L,
                new ReviewSubmissionRequest("REJECTED", new ChecklistDto(), "Missing captions on Telugu video"));
        assertEquals("REJECTED", rejected.getStatus());
        assertFalse(rejected.isAccessibilityVerified());
    }

    @Test
    void approveRejectsIncompleteVariantsWith422() {
        pendingResource.setVariants(List.of());
        when(resourceRepository.findDetailedById(10L)).thenReturn(Optional.of(pendingResource));
        ChecklistDto full = new ChecklistDto(true, true, true, true, true);

        ApiException ex = assertThrows(ApiException.class, () -> reviewService.submitReview(
                reviewer, 10L, new ReviewSubmissionRequest("APPROVED", full, "Ok")));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getStatus());
    }
}
