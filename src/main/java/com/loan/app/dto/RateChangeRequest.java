package com.loan.app.dto;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.DecimalMin;
import java.math.BigDecimal;

public class RateChangeRequest {
    
    @NotNull(message = "New interest rate is required")
    @DecimalMin(value = "0.01", message = "Interest rate must be positive")
    private BigDecimal newInterestRate;
    
    @NotNull(message = "Effective installment number is required")
    @DecimalMin(value = "1", message = "Installment number must be positive")
    private Integer effectiveFromInstallment;

    // Constructors
    public RateChangeRequest() {
    }

    public RateChangeRequest(BigDecimal newInterestRate, Integer effectiveFromInstallment) {
        this.newInterestRate = newInterestRate;
        this.effectiveFromInstallment = effectiveFromInstallment;
    }

    // Getters and Setters
    public BigDecimal getNewInterestRate() {
        return newInterestRate;
    }

    public void setNewInterestRate(BigDecimal newInterestRate) {
        this.newInterestRate = newInterestRate;
    }

    public Integer getEffectiveFromInstallment() {
        return effectiveFromInstallment;
    }

    public void setEffectiveFromInstallment(Integer effectiveFromInstallment) {
        this.effectiveFromInstallment = effectiveFromInstallment;
    }
}

