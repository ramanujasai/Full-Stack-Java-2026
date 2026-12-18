package com.sample.controllers;

import com.sample.dto.*;
import com.sample.entity.User;
import com.sample.service.AdminService;
import com.sample.service.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final CurrentUserService currentUserService;

    public AdminController(AdminService adminService, CurrentUserService currentUserService) {
        this.adminService = adminService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserDto>> getUsers(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String role) {
        return ResponseEntity.ok(adminService.getUsers(q, role));
    }

    @PatchMapping({"/users/{id}/role", "/users/{id}/roles"})
    public ResponseEntity<AdminUserDto> updateUserRole(
            @PathVariable int id,
            @Valid @RequestBody RoleUpdateRequest request) {
        User admin = currentUserService.getCurrentUser();
        return ResponseEntity.ok(adminService.updateUserRoles(admin, id, request));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<AdminUserDto> updateUserStatus(
            @PathVariable int id,
            @RequestBody UserStatusRequest request) {
        User admin = currentUserService.getCurrentUser();
        return ResponseEntity.ok(adminService.updateUserStatus(admin, id, request.isActive()));
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsDto> getStats() {
        return ResponseEntity.ok(adminService.getStats());
    }

    @GetMapping("/resources")
    public ResponseEntity<Page<ResourceDto>> getAllResources(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.getAllResources(page, size));
    }

    @PatchMapping("/resources/{id}/status")
    public ResponseEntity<ResourceDto> updateResourceStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(adminService.updateResourceStatus(id, body.get("status")));
    }
}
