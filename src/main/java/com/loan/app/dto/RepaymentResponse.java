package com.loan.app.dto;

public class RepaymentResponse {
    private int installmentNumber;
    private String status;
    private String message;

    // Constructors
    public RepaymentResponse() {
    }

    public RepaymentResponse(int installmentNumber, String status, String message) {
        this.installmentNumber = installmentNumber;
        this.status = status;
        this.message = message;
    }

    // Getters and Setters
    public int getInstallmentNumber() {
        return installmentNumber;
    }

    public void setInstallmentNumber(int installmentNumber) {
        this.installmentNumber = installmentNumber;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}

