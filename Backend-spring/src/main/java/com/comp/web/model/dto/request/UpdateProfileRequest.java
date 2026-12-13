package com.comp.web.model.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Profile fields a user may change themselves. A null field is left unchanged; an empty one clears it. */
public record UpdateProfileRequest(
        @Size(max = 100, message = "Display name must be at most 100 characters")
        @JsonProperty("display_name") String displayName,

        @Size(max = 50, message = "Email is too long")
        @Email(message = "Invalid email format")
        String email,

        @Pattern(regexp = "^$|^[A-Za-z]{2}$", message = "Country must be a two-letter ISO code")
        @JsonProperty("country_code") String countryCode,

        @Size(max = 100, message = "Establishment must be at most 100 characters")
        String establishment,

        @Size(max = 255, message = "Image URL must be at most 255 characters")
        @Pattern(regexp = "^$|^https?://\\S+$", message = "Image URL must start with http:// or https://")
        @JsonProperty("profile_image_url") String profileImageUrl) {
}
