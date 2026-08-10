package com.voipplatform.pbxapi.security;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final TokenService tokens;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPasswordHash;

    public AuthController(TokenService tokens,
                          PasswordEncoder passwordEncoder,
                          @Value("${security.admin.username}") String adminUsername,
                          @Value("${security.admin.password-hash}") String adminPasswordHash) {
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPasswordHash = adminPasswordHash;
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {

        boolean userMatches = adminUsername.equals(request.username());
        boolean passwordMatches = passwordEncoder.matches(request.password(), adminPasswordHash);

        // Deliberately vague: revealing which half failed helps an attacker
        // enumerate valid usernames.
        if (!userMatches || !passwordMatches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        return new TokenResponse(
                tokens.issue(request.username(), "ROLE_ADMIN"),
                "Bearer",
                tokens.ttlSeconds()
        );
    }
}
