package com.comp.web.service.impl;

import com.comp.web.exception.ResourceNotFoundException;
import com.comp.web.exception.TokenRefreshException;
import com.comp.web.model.entity.Token;
import com.comp.web.model.entity.User;
import com.comp.web.repository.TokenRepository;
import com.comp.web.repository.UserRepository;
import com.comp.web.service.TokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class TokenServiceImpl implements TokenService {

    private static final Logger log = LoggerFactory.getLogger(TokenServiceImpl.class);

    private final TokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final long accessTokenDurationMs;
    private final long refreshTokenDurationMs;

    public TokenServiceImpl(TokenRepository tokenRepository,
                            UserRepository userRepository,
                            @Value("${app.jwt.expiration}") long accessTokenDurationMs,
                            @Value("${app.jwt.refresh-expiration}") long refreshTokenDurationMs) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.accessTokenDurationMs = accessTokenDurationMs;
        this.refreshTokenDurationMs = refreshTokenDurationMs;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Token> findByAccessToken(String accessToken) {
        return tokenRepository.findByAccessToken(accessToken);
    }

    @Override
    @Transactional
    public Token createToken(Long userId, String accessToken, String refreshToken) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        Instant now = Instant.now();
        Token token = new Token();
        token.setUser(user);
        token.setAccessToken(accessToken);
        token.setRefreshToken(refreshToken);
        token.setAccessTokenExpiryDate(now.plusMillis(accessTokenDurationMs));
        token.setRefreshTokenExpiryDate(now.plusMillis(refreshTokenDurationMs));
        token.setInvoked(false);
        return tokenRepository.save(token);
    }

    @Override
    @Transactional(noRollbackFor = TokenRefreshException.class)
    public Token consumeRefreshToken(String refreshToken) {
        Token token = tokenRepository.findByRefreshTokenForUpdate(refreshToken)
                .orElseThrow(() -> new TokenRefreshException("Refresh token is not valid. Please sign in again"));
        if (token.isInvoked()) {
            int revoked = tokenRepository.deleteByUser(token.getUser());
            log.warn("Refresh token reuse for user {}: revoked {} sessions", token.getUser().getId(), revoked);
            throw new TokenRefreshException("Refresh token was already used. Please sign in again");
        }
        if (token.getRefreshTokenExpiryDate().isBefore(Instant.now())) {
            tokenRepository.delete(token);
            throw new TokenRefreshException("Refresh token has expired. Please sign in again");
        }
        token.setInvoked(true);
        return tokenRepository.save(token);
    }

    @Override
    @Transactional
    public int deleteByUser(User user) {
        return tokenRepository.deleteByUser(user);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAccessTokenActive(String accessToken) {
        return tokenRepository.findByAccessToken(accessToken)
                .map(t -> !t.isInvoked() && t.getAccessTokenExpiryDate().isAfter(Instant.now()))
                .orElse(false);
    }

    /** Removes sessions whose refresh token can no longer be used. */
    @Scheduled(cron = "${app.tokens.cleanup-cron:0 17 * * * *}")
    @Transactional
    public void purgeExpiredTokens() {
        int removed = tokenRepository.deleteExpired(Instant.now());
        if (removed > 0) {
            log.info("Purged {} expired sessions", removed);
        }
    }
}
