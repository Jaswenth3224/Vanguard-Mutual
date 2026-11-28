package com.vanguard.settlement;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SettlementRepository extends JpaRepository<Settlement, Integer> {
    boolean existsByClaimId(int claimId);
}
