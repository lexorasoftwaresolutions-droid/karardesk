package com.propertyrenewal.manager.service;

import java.util.Optional;

public interface TokenService {

    String generateToken(String username);

    /** Returns the username inside a valid, unexpired token, or empty when the token is invalid. */
    Optional<String> extractUsername(String token);
}
