package com.vanguard.policy;

import java.time.LocalDate;
import jakarta.persistence.*;

@Entity
@Table(name = "policies")
public class Policy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String holderName;
    private String policyType;
    private double coverageLimit;
    private double remainingCoverage;
    private String status;
    private LocalDate expiryDate;

    public Policy() {}
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getHolderName() { return holderName; }
    public void setHolderName(String holderName) { this.holderName = holderName; }
    public String getPolicyType() { return policyType; }
    public void setPolicyType(String policyType) { this.policyType = policyType; }
    public double getCoverageLimit() { return coverageLimit; }
    public void setCoverageLimit(double coverageLimit) { this.coverageLimit = coverageLimit; }
    public double getRemainingCoverage() { return remainingCoverage; }
    public void setRemainingCoverage(double remainingCoverage) { this.remainingCoverage = remainingCoverage; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
}
