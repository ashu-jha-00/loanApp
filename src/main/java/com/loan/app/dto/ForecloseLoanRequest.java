package com.loan.app.dto;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

public class ForecloseLoanRequest {
    
    @NotNull(message = "Foreclosure date is required")
    private LocalDate foreclosureDate;

    // Constructors
    public ForecloseLoanRequest() {
    }

    public ForecloseLoanRequest(LocalDate foreclosureDate) {
        this.foreclosureDate = foreclosureDate;
    }

    // Getters and Setters
    public LocalDate getForeclosureDate() {
        return foreclosureDate;
    }

    public void setForeclosureDate(LocalDate foreclosureDate) {
        this.foreclosureDate = foreclosureDate;
    }
}

