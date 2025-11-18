package com.loan.app.entities;

import com.loan.app.enums.InterestType;
import javax.persistence.*;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "interest_rates")
public class InterestRate {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InterestType type;
    
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal baseRate;
    
    // For stepped interest rates: key = installment number, value = rate
    @ElementCollection
    @CollectionTable(name = "stepped_rates", joinColumns = @JoinColumn(name = "interest_rate_id"))
    @MapKeyColumn(name = "installment_number")
    @Column(name = "rate", precision = 5, scale = 2)
    private Map<Integer, BigDecimal> steppedRates = new HashMap<>();
    
    @Column(name = "effective_from_installment")
    private Integer effectiveFromInstallment;

    // Constructors
    public InterestRate() {
    }

    public InterestRate(InterestType type, BigDecimal baseRate) {
        this.type = type;
        this.baseRate = baseRate;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public InterestType getType() {
        return type;
    }

    public void setType(InterestType type) {
        this.type = type;
    }

    public BigDecimal getBaseRate() {
        return baseRate;
    }

    public void setBaseRate(BigDecimal baseRate) {
        this.baseRate = baseRate;
    }

    public Map<Integer, BigDecimal> getSteppedRates() {
        return steppedRates;
    }

    public void setSteppedRates(Map<Integer, BigDecimal> steppedRates) {
        this.steppedRates = steppedRates;
    }

    public Integer getEffectiveFromInstallment() {
        return effectiveFromInstallment;
    }

    public void setEffectiveFromInstallment(Integer effectiveFromInstallment) {
        this.effectiveFromInstallment = effectiveFromInstallment;
    }
}