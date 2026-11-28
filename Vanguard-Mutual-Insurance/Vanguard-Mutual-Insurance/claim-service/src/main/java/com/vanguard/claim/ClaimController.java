package com.vanguard.claim;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ClaimController {

    @Autowired
    ClaimRepository cr;

    @Autowired
    RestTemplate rt;

    @Value("${server.port}")
    String port;

    private Claim find(int id) {
        return cr.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Claim not found"));
    }

    // 1. Submit a claim
    @PostMapping("/claim")
    public Claim submit(@RequestBody Claim c) {
        if (c.getPolicyId() <= 0 || !Double.isFinite(c.getAmount()) || c.getAmount() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Valid policyId and positive amount are required");
        }
        c.setId(null);
        c.setStatus("SUBMITTED");
        c.setRemarks(null);
        return cr.save(c);
    }

    // 2. Validate: Claim -> Policy (coverage check)
    @PostMapping("/claim/{id}/validate")
    public Claim validate(@PathVariable int id) {
        Claim c = find(id);

        if (!"SUBMITTED".equals(c.getStatus()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Only SUBMITTED claims can be validated");

        Map<?, ?> r;
        try {
            r = rt.getForObject(URI.create("http://policy-service/policy/" + c.getPolicyId()
                    + "/validate?amount=" + BigDecimal.valueOf(c.getAmount()).toPlainString()),
                    Map.class);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Policy service unavailable");
        }

        boolean ok = r != null && Boolean.TRUE.equals(r.get("valid"));
        c.setStatus(ok ? "VALIDATED" : "REJECTED");
        c.setRemarks(r == null ? "No response from policy service" : String.valueOf(r.get("message")));
        return cr.save(c);
    }

    // 3. Payout: Claim -> Settlement -> Policy (deduct coverage)
    @PostMapping("/claim/{id}/payout")
    public Claim payout(@PathVariable int id) {
        Claim c = find(id);

        if (!"VALIDATED".equals(c.getStatus()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Claim must be VALIDATED");

        Map<?, ?> s;
        try {
            s = rt.postForObject(URI.create("http://settlement-service/settlement/payout"),
                Map.of("claimId", c.getId(), "policyId", c.getPolicyId(),
                       "amount", c.getAmount()), Map.class);
        } catch (HttpClientErrorException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Settlement rejected the payout (" + e.getStatusCode() + ")");
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Settlement service unavailable");
        }

        if (s == null || s.get("id") == null)
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "Settlement service returned no settlement id");

        c.setStatus("PAID");
        c.setRemarks("Settlement id " + s.get("id"));
        return cr.save(c);
    }

    @GetMapping("/claim/{id}")
    public Claim get(@PathVariable int id) {
        return find(id);
    }

    @GetMapping("/claim/instance")
    public String instance() {
        return "Claim service port: " + port;
    }
}