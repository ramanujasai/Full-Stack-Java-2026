package com.sample.service;

import com.sample.dto.BookmarkDto;
import com.sample.entity.Bookmark;
import com.sample.entity.LearningResource;
import com.sample.entity.ResourceStatus;
import com.sample.entity.User;
import com.sample.exception.ApiException;
import com.sample.repos.BookmarkRepository;
import com.sample.repos.LearningResourceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final LearningResourceRepository resourceRepository;
    private final ResourceService resourceService;

    public BookmarkService(BookmarkRepository bookmarkRepository,
                           LearningResourceRepository resourceRepository,
                           ResourceService resourceService) {
        this.bookmarkRepository = bookmarkRepository;
        this.resourceRepository = resourceRepository;
        this.resourceService = resourceService;
    }

    @Transactional
    public BookmarkDto addBookmark(User user, Long resourceId) {
        LearningResource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resource not found."));
        if (resource.getStatus() != ResourceStatus.APPROVED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only approved resources can be bookmarked.");
        }

        if (bookmarkRepository.existsByUserIdAndResourceId(user.getId(), resourceId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Resource is already bookmarked.");
        }

        Bookmark bookmark = bookmarkRepository.save(Bookmark.builder()
                .user(user)
                .resource(resource)
                .build());

        return toDto(bookmark);
    }

    @Transactional
    public void removeBookmark(User user, Long resourceId) {
        bookmarkRepository.deleteByUserIdAndResourceId(user.getId(), resourceId);
    }

    @Transactional(readOnly = true)
    public List<BookmarkDto> getMyBookmarks(User user) {
        return bookmarkRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    private BookmarkDto toDto(Bookmark bookmark) {
        LearningResource res = bookmark.getResource();
        return BookmarkDto.builder()
                .id(bookmark.getId())
                .createdAt(bookmark.getCreatedAt())
                .resource(resourceService.toDto(res, Set.of(res.getId()), null))
                .build();
    }
}
