package com.comp.web.service;

import com.comp.web.exception.BadRequestException;
import com.comp.web.exception.ConflictException;
import com.comp.web.exception.ResourceNotFoundException;
import com.comp.web.model.dto.request.ChangePasswordRequest;
import com.comp.web.model.dto.request.UpdateProfileRequest;
import com.comp.web.model.dto.response.AdminStatsResponse;
import com.comp.web.model.dto.response.UserProfileResponse;
import com.comp.web.model.entity.ERole;
import com.comp.web.model.entity.Role;
import com.comp.web.model.entity.User;
import com.comp.web.repository.ProblemRepository;
import com.comp.web.repository.ProblemSubmissionRepository;
import com.comp.web.repository.RoleRepository;
import com.comp.web.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Profiles, password changes, and user administration. */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ProblemRepository problemRepository;
    private final ProblemSubmissionRepository submissionRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, RoleRepository roleRepository,
                       ProblemRepository problemRepository, ProblemSubmissionRepository submissionRepository,
                       TokenService tokenService, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.problemRepository = problemRepository;
        this.submissionRepository = submissionRepository;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getMe(Long userId) {
        return toResponse(find(userId), true);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getPublicProfile(String username) {
        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", "username", username));
        return toResponse(user, false);
    }

    @Transactional
    public UserProfileResponse updateMe(Long userId, UpdateProfileRequest request) {
        User user = find(userId);
        if (request.displayName() != null) {
            user.setDisplayName(blankToNull(request.displayName()));
        }
        if (request.email() != null && !request.email().isBlank()) {
            String email = request.email().trim().toLowerCase(Locale.ROOT);
            if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, userId)) {
                throw new ConflictException("Email is already in use");
            }
            user.setEmail(email);
        }
        if (request.countryCode() != null) {
            String code = blankToNull(request.countryCode());
            user.setCountryCode(code == null ? null : code.toUpperCase(Locale.ROOT));
        }
        if (request.establishment() != null) {
            user.setEstablishment(blankToNull(request.establishment()));
        }
        if (request.profileImageUrl() != null) {
            user.setProfileImageUrl(blankToNull(request.profileImageUrl()));
        }
        return toResponse(userRepository.save(user), true);
    }

    /** Changes the password and signs the user out everywhere. */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = find(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        tokenService.deleteByUser(user);
    }

    @Transactional(readOnly = true)
    public Page<UserProfileResponse> listUsers(String query, Pageable pageable) {
        String q = blankToNull(query);
        return userRepository.search(q, pageable).map(u -> toResponse(u, true));
    }

    /**
     * Replaces a user's roles. ROLE_USER is always kept, and an admin cannot remove their own admin role,
     * so the site cannot be left without one by accident.
     */
    @Transactional
    public UserProfileResponse updateRoles(Long targetUserId, Set<ERole> requested, Long actingAdminId) {
        User user = find(targetUserId);
        Set<ERole> wanted = new HashSet<>(requested);
        wanted.add(ERole.ROLE_USER);
        if (targetUserId.equals(actingAdminId) && !wanted.contains(ERole.ROLE_ADMIN)) {
            throw new BadRequestException("You cannot remove your own admin role");
        }
        Set<Role> roles = new HashSet<>();
        for (ERole name : wanted) {
            roles.add(roleRepository.findByName(name)
                    .orElseThrow(() -> new IllegalStateException(name + " is missing from the roles table")));
        }
        user.setRoles(roles);
        User saved = userRepository.save(user);
        // Sessions carry roles only through the database lookup per request, but signing the user out makes
        // the change visible to their client at once.
        tokenService.deleteByUser(saved);
        return toResponse(saved, true);
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse stats() {
        return new AdminStatsResponse(
                userRepository.count(),
                userRepository.countByRole(ERole.ROLE_MODERATOR),
                userRepository.countByRole(ERole.ROLE_ADMIN),
                problemRepository.count(),
                submissionRepository.count(),
                submissionRepository.countByIsCorrectTrue());
    }

    private User find(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
    }

    private UserProfileResponse toResponse(User user, boolean includePrivate) {
        int score = user.getTotalScore() == null ? 0 : user.getTotalScore();
        Long solved = submissionRepository.countSolvedProblemsByUser(user);
        List<String> roles = user.getRoles().stream().map(r -> r.getName().name()).sorted().toList();
        return UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(includePrivate ? user.getEmail() : null)
                .displayName(user.getDisplayName())
                .countryCode(user.getCountryCode())
                .establishment(user.getEstablishment())
                .profileImageUrl(user.getProfileImageUrl())
                .totalScore(score)
                .solvedProblems(solved == null ? 0 : solved)
                .totalSubmissions(submissionRepository.countByUser(user))
                .globalRank((int) userRepository.countAhead(score, null, null) + 1)
                .roles(roles)
                .build();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
