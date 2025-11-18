package com.loan.app.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.DecimalMin;
import java.math.BigDecimal;

public class CreateLoanRequest {
    
    @NotBlank(message = "Customer ID is required")
    private String customerId;
    
    @NotNull(message = "Principal amount is required")
    @DecimalMin(value = "0.01", message = "Principal must be positive")
    private BigDecimal principal;
    
    @NotNull(message = "Tenure is required")
    @DecimalMin(value = "1", message = "Tenure must be positive")
    private Integer tenureMonths;
    
    @NotNull(message = "Interest rate is required")
    @DecimalMin(value = "0.01", message = "Interest rate must be positive")
    private BigDecimal interestRate;
    
    @NotBlank(message = "Interest type is required")
    private String interestType; // FIXED, FLOATING, STEP

    // Constructors
    public CreateLoanRequest() {
    }

    public CreateLoanRequest(String customerId, BigDecimal principal, Integer tenureMonths, 
                            BigDecimal interestRate, String interestType) {
        this.customerId = customerId;
        this.principal = principal;
        this.tenureMonths = tenureMonths;
        this.interestRate = interestRate;
        this.interestType = interestType;
    }

    // Getters and Setters
    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public BigDecimal getPrincipal() {
        return principal;
    }

    public void setPrincipal(BigDecimal principal) {
        this.principal = principal;
    }

    public Integer getTenureMonths() {
        return tenureMonths;
    }

    public void setTenureMonths(Integer tenureMonths) {
        this.tenureMonths = tenureMonths;
    }

    public BigDecimal getInterestRate() {
        return interestRate;
    }

    public void setInterestRate(BigDecimal interestRate) {
        this.interestRate = interestRate;
    }

    public String getInterestType() {
        return interestType;
    }

    public void setInterestType(String interestType) {
        this.interestType = interestType;
    }
}

