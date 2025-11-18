package com.loan.app.entities;

import javax.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "payment_allocations",
       uniqueConstraints = {
           @UniqueConstraint(name = "uk_payment_allocation", 
                           columnNames = {"payment_id", "allocation_index"})
       },
       indexes = {
           @Index(name = "idx_alloc_payment_id", columnList = "payment_id"),
           @Index(name = "idx_alloc_installment_id", columnList = "installment_id")
       })
public class PaymentAllocation {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "installment_id", nullable = false)
    private Installment installment;
    
    @Column(name = "amount_applied", nullable = false, precision = 15, scale = 2)
    private BigDecimal amountApplied;
    
    @Column(name = "balance_after_installment", nullable = false, precision = 15, scale = 2)
    private BigDecimal balanceAfterInstallment;
    
    @Column(name = "allocation_index", nullable = false)
    private Integer allocationIndex;
    
    // Constructors
    public PaymentAllocation() {
    }
    
    public PaymentAllocation(Payment payment, Installment installment, 
                           BigDecimal amountApplied, BigDecimal balanceAfterInstallment, 
                           Integer allocationIndex) {
        this.payment = payment;
        this.installment = installment;
        this.amountApplied = amountApplied;
        this.balanceAfterInstallment = balanceAfterInstallment;
        this.allocationIndex = allocationIndex;
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public Payment getPayment() {
        return payment;
    }
    
    public void setPayment(Payment payment) {
        this.payment = payment;
    }
    
    public Installment getInstallment() {
        return installment;
    }
    
    public void setInstallment(Installment installment) {
        this.installment = installment;
    }
    
    public BigDecimal getAmountApplied() {
        return amountApplied;
    }
    
    public void setAmountApplied(BigDecimal amountApplied) {
        this.amountApplied = amountApplied;
    }
    
    public BigDecimal getBalanceAfterInstallment() {
        return balanceAfterInstallment;
    }
    
    public void setBalanceAfterInstallment(BigDecimal balanceAfterInstallment) {
        this.balanceAfterInstallment = balanceAfterInstallment;
    }
    
    public Integer getAllocationIndex() {
        return allocationIndex;
    }
    
    public void setAllocationIndex(Integer allocationIndex) {
        this.allocationIndex = allocationIndex;
    }
}

