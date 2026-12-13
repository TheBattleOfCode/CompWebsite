package com.comp.web.service;

import com.comp.web.model.entity.Token;
import com.comp.web.model.entity.User;

import java.util.Optional;

public interface TokenService {

    Optional<Token> findByAccessToken(String accessToken);

    /** Stores a new access/refresh token pair for the user. */
    Token createToken(Long userId, String accessToken, String refreshToken);

    /**
     * Consumes a refresh token: it must exist, be unused and unexpired, and is marked used.
     * Presenting an already-used token is treated as theft, and every session of its user is revoked.
     *
     * @return the consumed token, with its user loaded
     */
    Token consumeRefreshToken(String refreshToken);

    /** Revokes every session of the user. */
    int deleteByUser(User user);

    /** Whether the access token is known, unused and unexpired. */
    boolean isAccessTokenActive(String accessToken);
}
