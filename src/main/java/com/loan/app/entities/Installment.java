package com.loan.app.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.loan.app.enums.InstallmentStatus;
import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "installments")
public class Installment {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "installment_number", nullable = false)
    private int installmentNumber;
    
    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;
    
    @Column(name = "principal_component", nullable = false, precision = 15, scale = 2)
    private BigDecimal principalComponent;
    
    @Column(name = "interest_component", nullable = false, precision = 15, scale = 2)
    private BigDecimal interestComponent;
    
    @Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalAmount;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InstallmentStatus status;

    @OneToMany(mappedBy = "installment", cascade = CascadeType.ALL)
    @JsonManagedReference
    private List<Repayment> repayments = new ArrayList<>();
    
    // NEW: Payment allocations (ledger style)
    @OneToMany(mappedBy = "installment", cascade = CascadeType.ALL)
    @OrderBy("allocationIndex ASC")
    private List<PaymentAllocation> paymentAllocations = new ArrayList<>();
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id")
    @JsonBackReference
    private LoanAccount loanAccount;
    
    // For partial payments
    @Column(name = "balance_remaining", precision = 15, scale = 2)
    private BigDecimal balanceRemaining;

    // Constructors
    public Installment() {
        this.status = InstallmentStatus.DUE;
    }

    public Installment(int installmentNumber, LocalDate dueDate, BigDecimal principalComponent, 
                       BigDecimal interestComponent, BigDecimal totalAmount) {
        this.installmentNumber = installmentNumber;
        this.dueDate = dueDate;
        this.principalComponent = principalComponent;
        this.interestComponent = interestComponent;
        this.totalAmount = totalAmount;
        this.status = InstallmentStatus.DUE;
        this.balanceRemaining = totalAmount;
    }
    
    public void addRepayment(Repayment repayment) {
        repayments.add(repayment);
        repayment.setInstallment(this);
    }

    // Calculate total paid - prefer new allocations, fallback to old repayments
    public BigDecimal getTotalPaid() {
        // NEW: Calculate from allocations if available
        if (!paymentAllocations.isEmpty()) {
            return paymentAllocations.stream()
                    .map(PaymentAllocation::getAmountApplied)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        
        // FALLBACK: Old repayments (for backward compatibility)
        return repayments.stream()
                .map(Repayment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public int getInstallmentNumber() {
        return installmentNumber;
    }

    public void setInstallmentNumber(int installmentNumber) {
        this.installmentNumber = installmentNumber;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public BigDecimal getPrincipalComponent() {
        return principalComponent;
    }

    public void setPrincipalComponent(BigDecimal principalComponent) {
        this.principalComponent = principalComponent;
    }

    public BigDecimal getInterestComponent() {
        return interestComponent;
    }

    public void setInterestComponent(BigDecimal interestComponent) {
        this.interestComponent = interestComponent;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public InstallmentStatus getStatus() {
        return status;
    }

    public void setStatus(InstallmentStatus status) {
        this.status = status;
    }

    public List<Repayment> getRepayments() {
        return repayments;
    }

    public LoanAccount getLoanAccount() {
        return loanAccount;
    }

    public void setLoanAccount(LoanAccount loanAccount) {
        this.loanAccount = loanAccount;
    }

    public BigDecimal getBalanceRemaining() {
        return balanceRemaining;
    }

    public void setBalanceRemaining(BigDecimal balanceRemaining) {
        this.balanceRemaining = balanceRemaining;
    }
    
    public List<PaymentAllocation> getPaymentAllocations() {
        return paymentAllocations;
    }
    
    public void setPaymentAllocations(List<PaymentAllocation> paymentAllocations) {
        this.paymentAllocations = paymentAllocations;
    }
}