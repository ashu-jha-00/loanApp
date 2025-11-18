package com.loan.app.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "repayments", uniqueConstraints = {
    @UniqueConstraint(columnNames = "transaction_id")
})
public class Repayment {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;
    
    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;
    
    @Column(nullable = false)
    private String mode; // UPI, ONLINE, CASH
    
    // Idempotency: Prevent duplicate payments
    @Column(name = "transaction_id", unique = true, nullable = false)
    private String transactionId;

    // Historical balance snapshot after this payment (for audit trail)
    @Column(name = "balance_after_payment", precision = 15, scale = 2)
    private BigDecimal balanceAfterPayment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "installment_id")
    @JsonBackReference
    private Installment installment;

    // Constructors
    public Repayment() {
    }

    public Repayment(BigDecimal amount, LocalDate paymentDate, String mode, String transactionId) {
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.mode = mode;
        this.transactionId = transactionId;
    }

    // Getters and Setters
    public Installment getInstallment() {
        return installment;
    }

    public void setInstallment(Installment installment) {
        this.installment = installment;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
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

    public BigDecimal getBalanceAfterPayment() {
        return balanceAfterPayment;
    }

    public void setBalanceAfterPayment(BigDecimal balanceAfterPayment) {
        this.balanceAfterPayment = balanceAfterPayment;
    }
}