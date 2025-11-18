package com.loan.app.dto;

public class CreateLoanResponse {
    private String loanId;
    private String message;
    private String status;

    // Constructors
    public CreateLoanResponse() {
    }

    public CreateLoanResponse(String loanId, String message, String status) {
        this.loanId = loanId;
        this.message = message;
        this.status = status;
    }

    // Getters and Setters
    public String getLoanId() {
        return loanId;
    }

    public void setLoanId(String loanId) {
        this.loanId = loanId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

