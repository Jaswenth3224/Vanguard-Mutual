package com.vanguard.policy;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/policy")
public class PolicyController {
    private final PolicyRepository repository;

    public PolicyController(PolicyRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public Policy create(@RequestBody Policy policy) {
        if (policy.getHolderName() == null || policy.getHolderName().isBlank()
                || policy.getCoverageLimit() <= 0 || !Double.isFinite(policy.getCoverageLimit())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Holder name and a positive coverage limit are required");
        }
        policy.setId(null);
        policy.setRemainingCoverage(policy.getCoverageLimit());
        policy.setStatus("ACTIVE");
        return repository.save(policy);
    }

    @GetMapping("/{id}")
    public Policy get(@PathVariable int id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Policy not found"));
    }

    @GetMapping("/{id}/validate")
    public Map<String, Object> validate(@PathVariable int id, @RequestParam double amount) {
        Policy policy = repository.findById(id).orElse(null);
        String message;
        boolean valid = false;

        if (policy == null) {
            message = "Policy not found";
        } else if (!"ACTIVE".equalsIgnoreCase(policy.getStatus())
                || (policy.getExpiryDate() != null && policy.getExpiryDate().isBefore(LocalDate.now()))) {
            message = "Policy is not active or has expired";
        } else if (!Double.isFinite(amount) || amount <= 0) {
            message = "Claim amount must be positive";
        } else if (amount > policy.getRemainingCoverage()) {
            message = "Claim exceeds remaining coverage: " + policy.getRemainingCoverage();
        } else {
            valid = true;
            message = "Claim is within policy coverage";
        }
        return Map.of("valid", valid, "message", message);
    }

    @PutMapping("/{id}/deduct")
    public Policy deduct(@PathVariable int id, @RequestParam double amount) {
        Policy policy = get(id);
        if (!Double.isFinite(amount) || amount <= 0 || amount > policy.getRemainingCoverage()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient or invalid coverage amount");
        }
        policy.setRemainingCoverage(policy.getRemainingCoverage() - amount);
        return repository.save(policy);
    }
}
