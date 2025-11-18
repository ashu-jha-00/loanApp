package com.loan.app.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import java.time.LocalDate;

public class RepaymentRequest {
    
    @NotNull(message = "Payment amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be positive")
    private BigDecimal amountPaid;
    
    @NotNull(message = "Payment date is required")
    private LocalDate paymentDate;
    
    @NotBlank(message = "Payment mode is required")
    private String mode; // UPI, ONLINE, CASH
    
    @NotBlank(message = "Transaction ID is required")
    private String transactionId;

    // Constructors
    public RepaymentRequest() {
    }

    public RepaymentRequest(BigDecimal amountPaid, LocalDate paymentDate, String mode, String transactionId) {
        this.amountPaid = amountPaid;
        this.paymentDate = paymentDate;
        this.mode = mode;
        this.transactionId = transactionId;
    }

    // Getters and Setters
    public BigDecimal getAmountPaid() {
        return amountPaid;
    }

    public void setAmountPaid(BigDecimal amountPaid) {
        this.amountPaid = amountPaid;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }
}

