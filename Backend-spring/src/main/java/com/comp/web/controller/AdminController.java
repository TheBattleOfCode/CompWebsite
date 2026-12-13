package com.comp.web.controller;

import com.comp.web.model.dto.request.UpdateRolesRequest;
import com.comp.web.model.dto.response.AdminStatsResponse;
import com.comp.web.model.dto.response.PageDto;
import com.comp.web.model.dto.response.SingleResultDto;
import com.comp.web.model.dto.response.UserProfileResponse;
import com.comp.web.service.UserService;
import com.comp.web.service.impl.UserDetailsImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Site statistics and user roles (admins only)")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/stats")
    @Operation(summary = "Site statistics")
    public ResponseEntity<SingleResultDto<AdminStatsResponse>> stats() {
        return ResponseEntity.ok(new SingleResultDto<>(userService.stats()));
    }

    @GetMapping("/users")
    @Operation(summary = "List users", description = "Optional q matches username or email")
    public ResponseEntity<PageDto<UserProfileResponse>> users(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(PageRequests.toDto(
                userService.listUsers(q, PageRequests.of(page, size, Sort.by("id")))));
    }

    @PutMapping("/users/{id}/roles")
    @Operation(summary = "Set a user's roles", description = "ROLE_USER is always kept; signs the user out")
    public ResponseEntity<SingleResultDto<UserProfileResponse>> updateRoles(
            @AuthenticationPrincipal UserDetailsImpl admin,
            @PathVariable Long id,
            @Valid @RequestBody UpdateRolesRequest request) {
        return ResponseEntity.ok(new SingleResultDto<>(userService.updateRoles(id, request.roles(), admin.getId())));
    }
}
