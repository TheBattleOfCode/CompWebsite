package com.comp.web.model.dto.request;

import com.comp.web.model.entity.ERole;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

/** The complete set of roles a user should have. ROLE_USER is always kept. */
public record UpdateRolesRequest(@NotEmpty(message = "At least one role is required") Set<ERole> roles) {
}
