package com.sample.service;

import com.sample.dto.*;
import com.sample.entity.*;
import com.sample.exception.ApiException;
import com.sample.repos.AccessibilityReviewRepository;
import com.sample.repos.BookmarkRepository;
import com.sample.repos.LearningResourceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResourceServiceTest {

    @Mock
    private LearningResourceRepository resourceRepository;
    @Mock
    private BookmarkRepository bookmarkRepository;
    @Mock
    private AccessibilityReviewRepository reviewRepository;

    private ResourceService resourceService;
    private User contributor;

    @BeforeEach
    void setUp() {
        resourceService = new ResourceService(resourceRepository, bookmarkRepository, reviewRepository);
        resourceService.setLowBandwidthMaxMb(10.0);
        contributor = User.builder().id(10).name("Arjun").email("arjun@openpath.edu").role(Role.CONTRIBUTOR).build();
    }

    @Test
    void createResourceSavesOneParentAndMultipleVariants() {
        ResourceRequest req = ResourceRequest.builder()
                .title("REST APIs in Telugu & Hindi")
                .topic("Spring Boot")
                .level("BEGINNER")
                .lowBandwidth(true)
                .variants(List.of(
                        VariantRequest.builder().languageCode("te").url("https://example.org/te.pdf").fileSizeMb(3.5).format("PDF").build(),
                        VariantRequest.builder().languageCode("hi").url("https://example.org/hi.mp4").fileSizeMb(18.0).format("VIDEO").build()
                ))
                .build();

        when(resourceRepository.save(any(LearningResource.class))).thenAnswer(inv -> {
            LearningResource saved = inv.getArgument(0);
            saved.setId(55L);
            return saved;
        });

        ResourceDto dto = resourceService.createResource(contributor, req);

        ArgumentCaptor<LearningResource> captor = ArgumentCaptor.forClass(LearningResource.class);
        verify(resourceRepository).save(captor.capture());
        LearningResource entity = captor.getValue();

        assertEquals(2, entity.getVariants().size());
        assertEquals(ResourceStatus.PENDING_REVIEW, entity.getStatus());
        assertEquals(55L, dto.getId());
        assertTrue(dto.isLowBandwidth());
        assertEquals(List.of("te", "hi"), dto.getAvailableLanguages());
        assertEquals(2, dto.getVariants().size());
        assertTrue(dto.getVariants().get(0).isLowBandwidth());
        assertFalse(dto.getVariants().get(1).isLowBandwidth());
        assertEquals("TEXT", dto.getVariants().get(0).getFormatGroup());
        assertEquals("VIDEO", dto.getVariants().get(1).getFormatGroup());
    }

    @Test
    void createResourceRejectsDuplicateLanguagesAndInvalidUrls() {
        ResourceRequest dupReq = ResourceRequest.builder()
                .title("Duplicate Lang")
                .topic("Java")
                .level("BEGINNER")
                .variants(List.of(
                        VariantRequest.builder().languageCode("TE").url("https://example.org/1").fileSizeMb(2.0).format("TEXT").build(),
                        VariantRequest.builder().languageCode("te").url("https://example.org/2").fileSizeMb(3.0).format("AUDIO").build()
                ))
                .build();

        ApiException dupEx = assertThrows(ApiException.class, () -> resourceService.createResource(contributor, dupReq));
        assertEquals(HttpStatus.BAD_REQUEST, dupEx.getStatus());
        assertTrue(dupEx.getMessage().toLowerCase().contains("duplicate"));

        ResourceRequest badUrlReq = ResourceRequest.builder()
                .title("Bad URL")
                .topic("Java")
                .level("BEGINNER")
                .variants(List.of(
                        VariantRequest.builder().languageCode("en").url("ftp://not-http.org/file").fileSizeMb(2.0).format("TEXT").build()
                ))
                .build();

        ApiException urlEx = assertThrows(ApiException.class, () -> resourceService.createResource(contributor, badUrlReq));
        assertEquals(HttpStatus.BAD_REQUEST, urlEx.getStatus());
        verify(resourceRepository, never()).save(any());
    }

    @Test
    void searchResourcesReturnsMatchingVariantsAndComputedLowBandwidthWithPagination() {
        LearningResource r = LearningResource.builder()
                .id(1L)
                .title("React State")
                .topic("React")
                .level(ResourceLevel.BEGINNER)
                .durationMinutes(25)
                .status(ResourceStatus.APPROVED)
                .accessibilityVerified(true)
                .createdBy(contributor)
                .build();
        r.addVariant(ResourceLanguageVariant.builder()
                .id(11L).languageCode("en").url("https://react.dev").fileSizeMb(1.2).format(ResourceFormat.ARTICLE).lowBandwidth(true).build());
        r.addVariant(ResourceLanguageVariant.builder()
                .id(12L).languageCode("te").url("https://react.dev/te").fileSizeMb(18.5).format(ResourceFormat.VIDEO).lowBandwidth(false).build());

        when(resourceRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(r)));
        when(resourceRepository.findWithVariantsByIdIn(List.of(1L))).thenReturn(List.of(r));

        PagedResponse<ResourceDto> page = resourceService.searchResources(
                null, List.of("te"), null, null, null, true,
                null, null, null, null, 0, 20, null);

        assertEquals(1, page.getTotalElements());
        assertEquals(0, page.getCurrentPage());
        assertEquals(1, page.getTotalPages());
        assertEquals(1, page.getContent().size());

        ResourceDto dto = page.getContent().get(0);
        // Computed across ALL variants (en is <= 10 MB)
        assertTrue(dto.isLowBandwidth());
        // Available languages still exposes all languages for badge display
        assertEquals(List.of("en", "te"), dto.getAvailableLanguages());
        // Nested variants filtered to matching language 'te'
        assertEquals(1, dto.getVariants().size());
        assertEquals("te", dto.getVariants().get(0).getLanguageCode());
    }

    @Test
    void getResourceByIdReturnsAllVariantsOr404() {
        LearningResource r = LearningResource.builder()
                .id(2L)
                .title("Accessibility")
                .topic("A11y")
                .level(ResourceLevel.BEGINNER)
                .durationMinutes(20)
                .status(ResourceStatus.APPROVED)
                .createdBy(contributor)
                .build();
        r.addVariant(ResourceLanguageVariant.builder()
                .id(21L).languageCode("en").url("https://a11y.org/en").fileSizeMb(0.5).format(ResourceFormat.TEXT).lowBandwidth(true).build());
        r.addVariant(ResourceLanguageVariant.builder()
                .id(22L).languageCode("hi").url("https://a11y.org/hi").fileSizeMb(4.0).format(ResourceFormat.AUDIO).lowBandwidth(true).build());

        when(resourceRepository.findDetailedById(2L)).thenReturn(Optional.of(r));
        when(reviewRepository.findTopByResourceIdOrderByReviewedAtDesc(2L)).thenReturn(Optional.empty());

        ResourceDto dto = resourceService.getResourceById(2L, null);
        assertEquals(2, dto.getVariants().size());

        when(resourceRepository.findDetailedById(999L)).thenReturn(Optional.empty());
        ApiException notFound = assertThrows(ApiException.class, () -> resourceService.getResourceById(999L, null));
        assertEquals(HttpStatus.NOT_FOUND, notFound.getStatus());
    }
}
