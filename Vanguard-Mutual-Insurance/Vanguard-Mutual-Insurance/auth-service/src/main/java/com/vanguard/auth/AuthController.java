package com.vanguard.auth;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AuthController {

    private final AuthRepository repo;
    private final BCryptPasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(AuthRepository repo, BCryptPasswordEncoder encoder, JwtService jwt) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    // Public sign-up. Always creates a POLICYHOLDER.
    @PostMapping("/auth/register")
    public Map<String, Object> register(@RequestBody LoginRequest req) {
        if (req.username() == null || req.username().isBlank()
                || req.password() == null || req.password().length() < 6)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Username required and password must be at least 6 characters");
        if (repo.existsByUsername(req.username()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");

        Auth saved = repo.save(new Auth(req.username(), encoder.encode(req.password()), "POLICYHOLDER"));
        return Map.of("id", saved.getId(), "username", saved.getUsername(), "role", saved.getRole());
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody LoginRequest req) {
        Auth user = req.username() == null ? null : repo.findByUsername(req.username()).orElse(null);
        if (user == null || req.password() == null
                || !encoder.matches(req.password(), user.getPassword()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");

        return Map.of("token", jwt.generate(user.getUsername(), user.getRole()),
                      "role", user.getRole(),
                      "expiresInSeconds", jwt.getExpirySeconds());
    }
}