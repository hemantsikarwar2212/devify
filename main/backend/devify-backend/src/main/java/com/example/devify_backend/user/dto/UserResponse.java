package com.example.devify_backend.user.dto;

import com.example.devify_backend.user.entity.Role;

public record UserResponse(
        Long id,
        String name,
        String email,
        Role role,
        boolean enabled,
        boolean emailVerified
) {
}