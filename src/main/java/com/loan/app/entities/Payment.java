package com.loan.app.entities;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "payments", 
       indexes = {
           @Index(name = "idx_external_txn", columnList = "external_txn_id"),
           @Index(name = "idx_payment_loan_id", columnList = "loan_id"),
           @Index(name = "idx_payment_date", columnList = "payment_date")
       })
public class Payment {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "external_txn_id", unique = true, nullable = false)
    private String externalTxnId;  // For idempotency
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    private LoanAccount loanAccount;
    
    @Column(name = "amount_total", nullable = false, precision = 15, scale = 2)
    private BigDecimal amountTotal;
    
    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;
    
    @Column(nullable = false, length = 50)
    private String mode;  // UPI, ONLINE, CASH
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @OneToMany(mappedBy = "payment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("allocationIndex ASC")
    private List<PaymentAllocation> allocations = new ArrayList<>();
    
    // Constructors
    public Payment() {
        this.createdAt = LocalDateTime.now();
    }
    
    public Payment(String externalTxnId, LoanAccount loanAccount, BigDecimal amountTotal, 
                   LocalDate paymentDate, String mode) {
        this.externalTxnId = externalTxnId;
        this.loanAccount = loanAccount;
        this.amountTotal = amountTotal;
        this.paymentDate = paymentDate;
        this.mode = mode;
        this.createdAt = LocalDateTime.now();
    }
    
    // Helper method
    public void addAllocation(PaymentAllocation allocation) {
        allocations.add(allocation);
        allocation.setPayment(this);
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getExternalTxnId() {
        return externalTxnId;
    }
    
    public void setExternalTxnId(String externalTxnId) {
        this.externalTxnId = externalTxnId;
    }
    
    public LoanAccount getLoanAccount() {
        return loanAccount;
    }
    
    public void setLoanAccount(LoanAccount loanAccount) {
        this.loanAccount = loanAccount;
    }
    
    public BigDecimal getAmountTotal() {
        return amountTotal;
    }
    
    public void setAmountTotal(BigDecimal amountTotal) {
        this.amountTotal = amountTotal;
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
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public List<PaymentAllocation> getAllocations() {
        return allocations;
    }
    
    public void setAllocations(List<PaymentAllocation> allocations) {
        this.allocations = allocations;
    }
}

