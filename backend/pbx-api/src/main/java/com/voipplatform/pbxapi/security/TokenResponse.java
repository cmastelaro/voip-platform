package com.voipplatform.pbxapi.security;

public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {
}
