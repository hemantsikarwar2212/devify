package com.example.devify_backend.auth.dto;

import com.example.devify_backend.user.enums.Role;
public record UpdateRoleResponse(String message, Role role) {
    public String getMessage() { return message; }
    public Role getRole() { return role; }
}