package com.hms.backend.user;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        String email,
        String fullName,
        boolean active,
        List<String> roles,
        Instant lastLoginAt,
        Instant createdAt) {

    public static UserResponse from(AppUser u) {
        return new UserResponse(
                u.getId(),
                u.getUsername(),
                u.getEmail(),
                u.getFullName(),
                u.isActive(),
                u.roleNames(),
                u.getLastLoginAt(),
                u.getCreatedAt());
    }
}