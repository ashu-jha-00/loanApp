package com.loan.app.dto;

public class RateChangeResponse {
    private String message;
    private int updatedFrom;

    // Constructors
    public RateChangeResponse() {
    }

    public RateChangeResponse(String message, int updatedFrom) {
        this.message = message;
        this.updatedFrom = updatedFrom;
    }

    // Getters and Setters
    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getUpdatedFrom() {
        return updatedFrom;
    }

    public void setUpdatedFrom(int updatedFrom) {
        this.updatedFrom = updatedFrom;
    }
}

