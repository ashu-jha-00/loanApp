package com.loan.app.dto;

import java.math.BigDecimal;

public class ForecloseLoanResponse {
    private String message;
    private BigDecimal foreclosureAmount;
    private String status;

    // Constructors
    public ForecloseLoanResponse() {
    }

    public ForecloseLoanResponse(String message, BigDecimal foreclosureAmount, String status) {
        this.message = message;
        this.foreclosureAmount = foreclosureAmount;
        this.status = status;
    }

    // Getters and Setters
    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public BigDecimal getForeclosureAmount() {
        return foreclosureAmount;
    }

    public void setForeclosureAmount(BigDecimal foreclosureAmount) {
        this.foreclosureAmount = foreclosureAmount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

