package com.sample.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "users")
public class User {
    private static final List<Role> CANONICAL_ORDER = List.of(
            Role.LEARNER, Role.CONTRIBUTOR, Role.REVIEWER, Role.ADMIN
    );

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String password;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(name = "role", nullable = false, length = 120)
    @Builder.Default
    private String role = "LEARNER";

    @Column(name = "preferred_language", length = 16)
    @Builder.Default
    private String preferredLanguage = "en";

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Set<Role> getRoleSet() {
        Set<Role> parsed = EnumSet.noneOf(Role.class);
        if (role != null && !role.isBlank()) {
            for (String token : role.split(",")) {
                String cleaned = token.trim().replaceFirst("^ROLE_", "").toUpperCase(Locale.ROOT);
                if (!cleaned.isEmpty()) {
                    try {
                        parsed.add(Role.valueOf(cleaned));
                    } catch (IllegalArgumentException ignored) {
                        // Ignore unknown legacy token
                    }
                }
            }
        }
        if (parsed.isEmpty()) {
            parsed.add(Role.LEARNER);
        }
        Set<Role> ordered = new LinkedHashSet<>();
        for (Role r : CANONICAL_ORDER) {
            if (parsed.contains(r)) {
                ordered.add(r);
            }
        }
        return ordered;
    }

    public void setRoleSet(Collection<Role> roleSet) {
        Set<Role> unique = EnumSet.noneOf(Role.class);
        if (roleSet != null) {
            for (Role r : roleSet) {
                if (r != null) {
                    unique.add(r);
                }
            }
        }
        if (unique.isEmpty()) {
            unique.add(Role.LEARNER);
        }
        List<String> names = new ArrayList<>();
        for (Role r : CANONICAL_ORDER) {
            if (unique.contains(r)) {
                names.add(r.name());
            }
        }
        this.role = String.join(",", names);
    }

    public void setRole(String role) {
        if (role == null || role.isBlank()) {
            this.role = Role.LEARNER.name();
            return;
        }
        this.role = role;
        setRoleSet(getRoleSet());
    }

    public void setRole(Role singleRole) {
        this.role = singleRole != null ? singleRole.name() : Role.LEARNER.name();
    }

    public Set<Role> getEffectiveRoles() {
        return getRoleSet();
    }

    public boolean hasRole(Role target) {
        return target != null && getRoleSet().contains(target);
    }

    public void setRolesAndPrimary(Collection<Role> nextRoles) {
        setRoleSet(nextRoles);
    }

    public static class UserBuilder {
        public UserBuilder role(String role) {
            this.role$value = role;
            this.role$set = true;
            return this;
        }

        public UserBuilder role(Role singleRole) {
            this.role$value = singleRole != null ? singleRole.name() : Role.LEARNER.name();
            this.role$set = true;
            return this;
        }
    }

    @PrePersist
    @PreUpdate
    protected void normalizeDefaults() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (preferredLanguage == null || preferredLanguage.isBlank()) {
            preferredLanguage = "en";
        }
        setRoleSet(getRoleSet());
    }
}
