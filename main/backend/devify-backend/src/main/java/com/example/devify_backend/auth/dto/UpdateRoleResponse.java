package com.example.devify_backend.auth.dto;

import com.example.devify_backend.user.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRoleResponse {
    private String message;
    private Role role;
}