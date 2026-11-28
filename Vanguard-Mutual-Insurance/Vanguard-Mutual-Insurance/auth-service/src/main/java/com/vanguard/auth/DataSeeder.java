package com.vanguard.auth;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final AuthRepository repo;
    private final BCryptPasswordEncoder encoder;

    public DataSeeder(AuthRepository repo, BCryptPasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (!repo.existsByUsername("adjuster1"))
            repo.save(new Auth("adjuster1", encoder.encode("adjuster123"), "ADJUSTER"));
        if (!repo.existsByUsername("holder1"))
            repo.save(new Auth("holder1", encoder.encode("holder123"), "POLICYHOLDER"));
    }
}