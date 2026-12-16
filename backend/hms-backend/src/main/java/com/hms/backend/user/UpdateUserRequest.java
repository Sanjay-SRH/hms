package com.hms.backend.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdateUserRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(max = 150) String fullName,
        @NotEmpty Set<String> roles) {
}