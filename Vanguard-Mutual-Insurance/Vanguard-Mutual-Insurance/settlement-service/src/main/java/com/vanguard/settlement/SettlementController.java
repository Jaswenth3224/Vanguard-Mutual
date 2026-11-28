package com.vanguard.settlement;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/settlement")
public class SettlementController {
    private final SettlementRepository repository;
    private final RestTemplate restTemplate;

    public SettlementController(SettlementRepository repository, RestTemplate restTemplate) {
        this.repository = repository;
        this.restTemplate = restTemplate;
    }

    @PostMapping("/payout")
    public Settlement payout(@RequestBody Settlement settlement) {
        if (settlement.getClaimId() <= 0 || settlement.getPolicyId() <= 0
                || !Double.isFinite(settlement.getAmount()) || settlement.getAmount() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Positive claim ID, policy ID and payout amount are required");
        }
        if (repository.existsByClaimId(settlement.getClaimId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A settlement already exists for this claim");
        }
        try {
            restTemplate.put("http://policy-service/policy/{id}/deduct?amount={amount}",
                    null, settlement.getPolicyId(), settlement.getAmount());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Policy coverage deduction failed; payout was not recorded", ex);
        }
        settlement.setId(null);
        settlement.setStatus("PAID");
        settlement.setPaidOn(LocalDateTime.now());
        return repository.save(settlement);
    }

    @GetMapping("/{id}")
    public Settlement get(@PathVariable int id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Settlement not found"));
    }

    @GetMapping
    public List<Settlement> all() { return repository.findAll(); }
}
