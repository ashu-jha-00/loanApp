package com.loan.app.services;

import com.loan.app.dto.LoanDetailsResponse;
import com.loan.app.entities.Customer;
import com.loan.app.entities.Installment;
import com.loan.app.entities.InterestRate;
import com.loan.app.entities.LoanAccount;
import com.loan.app.enums.InterestType;
import com.loan.app.enums.InstallmentStatus;
import com.loan.app.enums.LoanStatus;
import com.loan.app.exceptions.InvalidOperationException;
import com.loan.app.exceptions.ResourceNotFoundException;
import com.loan.app.repositories.CustomerRepository;
import com.loan.app.repositories.LoanAccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class LoanService {

    @Autowired
    private LoanAccountRepository loanAccountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ScheduleService scheduleService;

    @Autowired
    private ChargeService chargeService;

    /**
     * Create a new loan account
     */
    @Transactional
    public LoanAccount createLoan(String customerId, BigDecimal principal,
                                  BigDecimal interestRate, String interestTypeStr,
                                  int tenureMonths) {
        // Validate customer exists
        Customer customer = customerRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + customerId));

        // Validate inputs
        if (principal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidOperationException("Principal amount must be positive");
        }
        if (tenureMonths <= 0) {
            throw new InvalidOperationException("Tenure must be positive");
        }
        if (interestRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidOperationException("Interest rate must be positive");
        }

        // Parse interest type
        InterestType interestType;
        try {
            interestType = InterestType.valueOf(interestTypeStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidOperationException("Invalid interest type: " + interestTypeStr);
        }

        // Create interest rate entity
        InterestRate interestRateEntity = new InterestRate(interestType, interestRate);

        // Generate unique loan ID
        String loanId = "LOAN" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        // Create loan account
        LoanAccount loan = new LoanAccount(
                loanId,
                customer,
                principal,
                interestRateEntity,
                tenureMonths,
                LocalDate.now()
        );

        // Generate EMI schedule
        List<Installment> schedule = scheduleService.generateSchedule(loan);
        for (Installment installment : schedule) {
            loan.addInstallment(installment);
        }

        // Save loan
        LoanAccount savedLoan = loanAccountRepository.save(loan);

        // Add loan to customer
        customer.addLoanAccount(savedLoan);
        customerRepository.save(customer);

        return savedLoan;
    }

    /**
     * Foreclose a loan
     * Applies foreclosure charge and closes the loan
     */
    @Transactional
    public BigDecimal forecloseLoan(String loanId, LocalDate foreclosureDate) {
        LoanAccount loan = loanAccountRepository.findByLoanId(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found: " + loanId));

        // Validate loan is active
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new InvalidOperationException("Only active loans can be foreclosed");
        }

        // Check if all previous dues are cleared
        boolean hasPendingDues = loan.getSchedule().stream()
                .anyMatch(inst -> inst.getDueDate().isBefore(foreclosureDate) &&
                        inst.getStatus() != InstallmentStatus.PAID);

        if (hasPendingDues) {
            throw new InvalidOperationException(
                    "Cannot foreclose loan with pending dues. Please clear all overdue installments first."
            );
        }

        // Calculate outstanding principal + interest for future installments
        BigDecimal outstandingAmount = BigDecimal.ZERO;
        for (Installment installment : loan.getSchedule()) {
            if (installment.getStatus() != InstallmentStatus.PAID) {
                outstandingAmount = outstandingAmount.add(installment.getPrincipalComponent());
                // Include interest only for current/upcoming installment
                if (!installment.getDueDate().isAfter(foreclosureDate.plusMonths(1))) {
                    outstandingAmount = outstandingAmount.add(installment.getInterestComponent());
                }
            }
        }

        // Apply foreclosure charge
        chargeService.applyForeclosureCharge(loan, foreclosureDate);

        // Calculate total foreclosure amount
        BigDecimal foreclosureCharge = loan.getCharges().stream()
                .filter(ch -> ch.getType() == com.loan.app.enums.ChargeType.FORECLOSURE)
                .map(ch -> ch.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalForeclosureAmount = outstandingAmount.add(foreclosureCharge);

        // Mark loan as foreclosed
        loan.setStatus(LoanStatus.FORECLOSED);
        loanAccountRepository.save(loan);

        return totalForeclosureAmount;
    }

    /**
     * Get loan by loan ID
     */
    public LoanAccount getLoanByLoanId(String loanId) {
        return loanAccountRepository.findByLoanId(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found: " + loanId));
    }

    public LoanDetailsResponse getLoanDetails(String loanId) {
        LoanAccount loan = loanAccountRepository.findByLoanId(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found: " + loanId));

        // Calculate metrics
        long paidCount = loan.getSchedule().stream()
                .filter(i -> i.getStatus() == InstallmentStatus.PAID)
                .count();

        BigDecimal outstanding = loan.getSchedule().stream()
                .filter(i -> i.getStatus() != InstallmentStatus.PAID)
                .map(Installment::getBalanceRemaining)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Use constructor
        return new LoanDetailsResponse(
                loan.getLoanId(),
                loan.getCustomer().getCustomerId(),
                loan.getCustomer().getName(),
                loan.getPrincipal(),
                loan.getTenureMonths(),
                loan.getInterestRate().getBaseRate(),
                loan.getInterestRate().getType().name(),
                loan.getStartDate(),
                loan.getStatus().name(),
                loan.getSchedule().size(),
                (int) paidCount,
                outstanding
        );
    }
}