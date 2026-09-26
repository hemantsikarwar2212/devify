package com.example.devify_backend.user.dto;

import com.example.devify_backend.user.enums.Role;
public record UpdateRoleRequest(Role role) {
    public Role getRole() { return role; }
}
