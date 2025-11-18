package com.loan.app.dto;

import java.math.BigDecimal;

public class ChargeResponse {
    private String message;
    private BigDecimal chargeAmount;

    // Constructors
    public ChargeResponse() {
    }

    public ChargeResponse(String message, BigDecimal chargeAmount) {
        this.message = message;
        this.chargeAmount = chargeAmount;
    }

    // Getters and Setters
    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public BigDecimal getChargeAmount() {
        return chargeAmount;
    }

    public void setChargeAmount(BigDecimal chargeAmount) {
        this.chargeAmount = chargeAmount;
    }
}

