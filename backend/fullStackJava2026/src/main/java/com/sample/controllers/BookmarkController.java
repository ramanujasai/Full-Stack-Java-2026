package com.sample.controllers;

import com.sample.dto.BookmarkDto;
import com.sample.entity.User;
import com.sample.service.BookmarkService;
import com.sample.service.CurrentUserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookmarks")
@PreAuthorize("isAuthenticated()")
public class BookmarkController {

    private final BookmarkService bookmarkService;
    private final CurrentUserService currentUserService;

    public BookmarkController(BookmarkService bookmarkService, CurrentUserService currentUserService) {
        this.bookmarkService = bookmarkService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/me")
    public ResponseEntity<List<BookmarkDto>> getMyBookmarks() {
        User user = currentUserService.getCurrentUser();
        return ResponseEntity.ok(bookmarkService.getMyBookmarks(user));
    }
}
