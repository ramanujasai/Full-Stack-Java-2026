package com.sample.service;

import com.sample.dto.EnrollmentDto;
import com.sample.dto.ProgressUpdateRequest;
import com.sample.entity.*;
import com.sample.exception.ApiException;
import com.sample.repos.EnrollmentRepository;
import com.sample.repos.LearningPathRepository;
import com.sample.repos.PathItemRepository;
import com.sample.repos.ProgressRepository;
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
class EnrollmentServiceTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private LearningPathRepository pathRepository;
    @Mock
    private PathItemRepository pathItemRepository;
    @Mock
    private ProgressRepository progressRepository;
    @Mock
    private NotificationService notificationService;

    private EnrollmentService enrollmentService;
    private User learner;
    private PathItem step1;
    private PathItem step2;
    private Enrollment enrollment;

    @BeforeEach
    void setUp() {
        enrollmentService = new EnrollmentService(
                enrollmentRepository, pathRepository, pathItemRepository, progressRepository, notificationService);

        learner = User.builder().id(5).name("Priya").email("priya@openpath.edu").role(Role.LEARNER).build();
        LearningResource r1 = LearningResource.builder()
                .id(1L).title("Step 1").durationMinutes(10).build();
        r1.addVariant(ResourceLanguageVariant.builder()
                .id(101L).languageCode("en").format(ResourceFormat.ARTICLE).url("https://a.test").fileSizeMb(0.5).build());
        LearningResource r2 = LearningResource.builder()
                .id(2L).title("Step 2").durationMinutes(15).build();
        r2.addVariant(ResourceLanguageVariant.builder()
                .id(102L).languageCode("en").format(ResourceFormat.VIDEO).url("https://b.test").fileSizeMb(12.0).build());

        LearningPath path = LearningPath.builder()
                .id(100L).title("Web Foundations").topic("Web").level(ResourceLevel.BEGINNER)
                .status(PathStatus.PUBLISHED).build();

        step1 = PathItem.builder().id(11L).learningPath(path).resource(r1).sequenceNo(1).build();
        step2 = PathItem.builder().id(12L).learningPath(path).resource(r2).sequenceNo(2).prerequisiteSequenceNo(1).build();
        path.setItems(List.of(step1, step2));

        enrollment = Enrollment.builder().id(50L).user(learner).learningPath(path).status(EnrollmentStatus.ENROLLED).build();
    }

    @Test
    void updateProgressEnforcesPrerequisites() {
        Progress p1 = Progress.builder().id(1L).enrollment(enrollment).pathItem(step1).status(ProgressStatus.NOT_STARTED).build();
        Progress p2 = Progress.builder().id(2L).enrollment(enrollment).pathItem(step2).status(ProgressStatus.NOT_STARTED).build();

        when(enrollmentRepository.findById(50L)).thenReturn(Optional.of(enrollment));
        when(pathItemRepository.findById(12L)).thenReturn(Optional.of(step2));
        when(progressRepository.findByEnrollmentIdOrderByPathItemSequenceNoAsc(50L)).thenReturn(List.of(p1, p2));

        ApiException ex = assertThrows(ApiException.class,
                () -> enrollmentService.updateProgress(learner, 50L, 12L, new ProgressUpdateRequest("COMPLETED")));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void completingAllStepsMarksEnrollmentCompleted() {
        Progress p1 = Progress.builder().id(1L).enrollment(enrollment).pathItem(step1).status(ProgressStatus.COMPLETED).build();
        Progress p2 = Progress.builder().id(2L).enrollment(enrollment).pathItem(step2).status(ProgressStatus.NOT_STARTED).build();

        when(enrollmentRepository.findById(50L)).thenReturn(Optional.of(enrollment));
        when(pathItemRepository.findById(12L)).thenReturn(Optional.of(step2));
        when(progressRepository.findByEnrollmentIdOrderByPathItemSequenceNoAsc(50L)).thenReturn(List.of(p1, p2));
        when(progressRepository.save(any(Progress.class))).thenAnswer(inv -> inv.getArgument(0));
        when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(inv -> inv.getArgument(0));

        EnrollmentDto dto = enrollmentService.updateProgress(learner, 50L, 12L, new ProgressUpdateRequest("COMPLETED"));

        assertEquals("COMPLETED", dto.getStatus());
        assertEquals(100, dto.getCompletionPercent());
        verify(notificationService).notify(eq(learner), anyString(), anyString(), eq("PATH_COMPLETED"));
    }
}
