package com.comp.web.model.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank(message = "Current password is required")
        @JsonProperty("current_password") String currentPassword,

        @NotBlank(message = "New password is required")
        @Size(min = 6, max = 40, message = "Password must be between 6 and 40 characters")
        @JsonProperty("new_password") String newPassword) {
}
