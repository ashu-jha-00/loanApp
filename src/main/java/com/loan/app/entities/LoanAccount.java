package com.loan.app.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.loan.app.enums.LoanStatus;
import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "loan_accounts")
public class LoanAccount {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "loan_id", unique = true, nullable = false)
    private String loanId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    @JsonBackReference
    private Customer customer;
    
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal principal;
    
    @ManyToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "interest_rate_id")
    private InterestRate interestRate;
    
    @Column(name = "tenure_months", nullable = false)
    private int tenureMonths;
    
    @OneToMany(mappedBy = "loanAccount", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<Installment> schedule = new ArrayList<>();
    
    @OneToMany(mappedBy = "loanAccount", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<Charge> charges = new ArrayList<>();
    
    // NEW: Link to payments (ledger style)
    @OneToMany(mappedBy = "loanAccount", cascade = CascadeType.ALL)
    @OrderBy("paymentDate DESC")
    private List<Payment> payments = new ArrayList<>();
    
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanStatus status;
    
    @Version
    private Long version; // For optimistic locking to handle concurrency

    // Constructors
    public LoanAccount() {
        this.status = LoanStatus.ACTIVE;
    }

    public LoanAccount(String loanId, Customer customer, BigDecimal principal, 
                       InterestRate interestRate, int tenureMonths, LocalDate startDate) {
        this.loanId = loanId;
        this.customer = customer;
        this.principal = principal;
        this.interestRate = interestRate;
        this.tenureMonths = tenureMonths;
        this.startDate = startDate;
        this.status = LoanStatus.ACTIVE;
    }

    // Helper methods
    public void addInstallment(Installment installment) {
        schedule.add(installment);
        installment.setLoanAccount(this);
    }

    public void addCharge(Charge charge) {
        charges.add(charge);
        charge.setLoanAccount(this);
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLoanId() {
        return loanId;
    }

    public void setLoanId(String loanId) {
        this.loanId = loanId;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public BigDecimal getPrincipal() {
        return principal;
    }

    public void setPrincipal(BigDecimal principal) {
        this.principal = principal;
    }

    public InterestRate getInterestRate() {
        return interestRate;
    }

    public void setInterestRate(InterestRate interestRate) {
        this.interestRate = interestRate;
    }

    public int getTenureMonths() {
        return tenureMonths;
    }

    public void setTenureMonths(int tenureMonths) {
        this.tenureMonths = tenureMonths;
    }

    public List<Installment> getSchedule() {
        return schedule;
    }

    public void setSchedule(List<Installment> schedule) {
        this.schedule = schedule;
    }

    public List<Charge> getCharges() {
        return charges;
    }

    public void setCharges(List<Charge> charges) {
        this.charges = charges;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public void setStatus(LoanStatus status) {
        this.status = status;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
    
    public List<Payment> getPayments() {
        return payments;
    }
    
    public void setPayments(List<Payment> payments) {
        this.payments = payments;
    }
}