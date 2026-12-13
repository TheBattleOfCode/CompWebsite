package com.comp.web.service.impl;

import com.comp.web.exception.ConflictException;
import com.comp.web.exception.ResourceNotFoundException;
import com.comp.web.model.dto.request.LoginRequest;
import com.comp.web.model.dto.request.SignupRequest;
import com.comp.web.model.dto.request.TokenRefreshRequest;
import com.comp.web.model.dto.response.JwtResponse;
import com.comp.web.model.dto.response.MessageResponse;
import com.comp.web.model.dto.response.TokenRefreshResponse;
import com.comp.web.model.entity.ERole;
import com.comp.web.model.entity.Role;
import com.comp.web.model.entity.Token;
import com.comp.web.model.entity.User;
import com.comp.web.repository.RoleRepository;
import com.comp.web.repository.UserRepository;
import com.comp.web.security.jwt.JwtUtilsInterface;
import com.comp.web.service.AuthService;
import com.comp.web.service.TokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder encoder;
    private final JwtUtilsInterface jwtUtils;
    private final TokenService tokenService;

    public AuthServiceImpl(AuthenticationManager authenticationManager,
                           UserRepository userRepository,
                           RoleRepository roleRepository,
                           PasswordEncoder encoder,
                           JwtUtilsInterface jwtUtils,
                           TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.encoder = encoder;
        this.jwtUtils = jwtUtils;
        this.tokenService = tokenService;
    }

    @Override
    @Transactional
    public JwtResponse authenticateUser(LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        String jwt = jwtUtils.generateJwtToken(authentication);
        Token token = tokenService.createToken(userDetails.getId(), jwt, newRefreshToken());
        List<String> roles = userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();

        return JwtResponse.builder()
                .token(jwt)
                .refreshToken(token.getRefreshToken())
                .id(userDetails.getId())
                .username(userDetails.getUsername())
                .email(userDetails.getEmail())
                .roles(roles)
                .build();
    }

    @Override
    @Transactional
    public MessageResponse registerUser(SignupRequest signupRequest) {
        String username = signupRequest.getUsername().trim();
        String email = signupRequest.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Username is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email is already in use");
        }

        Role userRole = roleRepository.findByName(ERole.ROLE_USER)
                .orElseThrow(() -> new IllegalStateException("ROLE_USER is missing from the roles table"));
        User user = new User(username, email, encoder.encode(signupRequest.getPassword()));
        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        user.setRoles(roles);
        user.setTotalScore(0);
        userRepository.save(user);
        return new MessageResponse("User registered successfully!");
    }

    /** Rotates the session: the presented refresh token is used up and a new pair is issued. */
    @Override
    @Transactional(noRollbackFor = com.comp.web.exception.TokenRefreshException.class)
    public TokenRefreshResponse refreshToken(TokenRefreshRequest request) {
        Token consumed = tokenService.consumeRefreshToken(request.getRefreshToken());
        User user = consumed.getUser();
        String newAccessToken = jwtUtils.generateTokenFromUsername(user.getUsername());
        Token fresh = tokenService.createToken(user.getId(), newAccessToken, newRefreshToken());
        return TokenRefreshResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(fresh.getRefreshToken())
                .build();
    }

    @Override
    @Transactional
    public MessageResponse logoutUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        tokenService.deleteByUser(user);
        return new MessageResponse("Log out successful!");
    }

    @Override
    public boolean validateAccessToken(String accessToken) {
        return jwtUtils.validateJwtToken(accessToken) && tokenService.isAccessTokenActive(accessToken);
    }

    /** 256 random bits, URL-safe: refresh tokens are bearer secrets and must not be guessable. */
    private static String newRefreshToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
