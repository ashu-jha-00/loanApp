package com.loan.app.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class LoanDetailsResponse {
    private String loanId;
    private String customerId;
    private String customerName;
    private BigDecimal principal;
    private int tenureMonths;
    private BigDecimal interestRate;
    private String interestType;
    private LocalDate startDate;
    private String status;
    private int totalInstallments;
    private int paidInstallments;
    private BigDecimal outstandingAmount;

    // Public constructor
    public LoanDetailsResponse() {}

    public LoanDetailsResponse(String loanId, String customerId, String customerName,
                               BigDecimal principal, int tenureMonths, BigDecimal interestRate,
                               String interestType, LocalDate startDate, String status,
                               int totalInstallments, int paidInstallments, BigDecimal outstandingAmount) {
        this.loanId = loanId;
        this.customerId = customerId;
        this.customerName = customerName;
        this.principal = principal;
        this.tenureMonths = tenureMonths;
        this.interestRate = interestRate;
        this.interestType = interestType;
        this.startDate = startDate;
        this.status = status;
        this.totalInstallments = totalInstallments;
        this.paidInstallments = paidInstallments;
        this.outstandingAmount = outstandingAmount;
    }

    // Static builder method
    public static Builder builder() {
        return new Builder();
    }

    // Builder class
    public static class Builder {
        private LoanDetailsResponse response = new LoanDetailsResponse();

        public Builder loanId(String loanId) {
            response.loanId = loanId;
            return this;
        }

        public Builder customerId(String customerId) {
            response.customerId = customerId;
            return this;
        }

        public Builder customerName(String customerName) {
            response.customerName = customerName;
            return this;
        }

        public Builder principal(BigDecimal principal) {
            response.principal = principal;
            return this;
        }

        public Builder tenureMonths(int tenureMonths) {
            response.tenureMonths = tenureMonths;
            return this;
        }

        public Builder interestRate(BigDecimal interestRate) {
            response.interestRate = interestRate;
            return this;
        }

        public Builder interestType(String interestType) {
            response.interestType = interestType;
            return this;
        }

        public Builder startDate(LocalDate startDate) {
            response.startDate = startDate;
            return this;
        }

        public Builder status(String status) {
            response.status = status;
            return this;
        }

        public Builder totalInstallments(int totalInstallments) {
            response.totalInstallments = totalInstallments;
            return this;
        }

        public Builder paidInstallments(int paidInstallments) {
            response.paidInstallments = paidInstallments;
            return this;
        }

        public Builder outstandingAmount(BigDecimal outstandingAmount) {
            response.outstandingAmount = outstandingAmount;
            return this;
        }

        public LoanDetailsResponse build() {
            return response;
        }
    }

    // Getters
    public String getLoanId() { return loanId; }
    public String getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public BigDecimal getPrincipal() { return principal; }
    public int getTenureMonths() { return tenureMonths; }
    public BigDecimal getInterestRate() { return interestRate; }
    public String getInterestType() { return interestType; }
    public LocalDate getStartDate() { return startDate; }
    public String getStatus() { return status; }
    public int getTotalInstallments() { return totalInstallments; }
    public int getPaidInstallments() { return paidInstallments; }
    public BigDecimal getOutstandingAmount() { return outstandingAmount; }
}