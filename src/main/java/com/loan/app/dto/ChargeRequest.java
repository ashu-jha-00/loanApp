package com.loan.app.dto;

import javax.validation.constraints.Positive;
import java.time.LocalDate;

public class ChargeRequest {
    
    @Positive(message = "Installment number must be positive")
    private Integer installmentNumber;
    
    private LocalDate foreclosureDate;

    // Constructors
    public ChargeRequest() {
    }

    public ChargeRequest(Integer installmentNumber) {
        this.installmentNumber = installmentNumber;
    }

    // Getters and Setters
    public Integer getInstallmentNumber() {
        return installmentNumber;
    }

    public void setInstallmentNumber(Integer installmentNumber) {
        this.installmentNumber = installmentNumber;
    }

    public LocalDate getForeclosureDate() {
        return foreclosureDate;
    }

    public void setForeclosureDate(LocalDate foreclosureDate) {
        this.foreclosureDate = foreclosureDate;
    }
}

