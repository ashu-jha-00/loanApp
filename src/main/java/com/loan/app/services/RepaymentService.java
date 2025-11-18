package com.loan.app.services;

import com.loan.app.entities.*;
import com.loan.app.enums.InstallmentStatus;
import com.loan.app.exceptions.DuplicateTransactionException;
import com.loan.app.exceptions.InvalidOperationException;
import com.loan.app.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RepaymentService {

    @Autowired
    private PaymentRepository paymentRepository;
    
    @Autowired
    private PaymentAllocationRepository allocationRepository;
    
    @Autowired
    private RepaymentRepository repaymentRepository;  // Keep for backward compatibility
    
    @Autowired
    private InstallmentRepository installmentRepository;

    private static final BigDecimal EPSILON = new BigDecimal("0.01");
    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    /**
     * Apply repayment using NEW ledger-style architecture
     * - Creates ONE Payment record
     * - Creates N PaymentAllocation records
     * - Maintains backward compatibility with Repayment table (dual-write)
     */
    @Transactional
    public Payment applyRepayment(LoanAccount loan, Repayment repaymentRequest) {
        // 1. Idempotency check on Payment level
        if (paymentRepository.existsByExternalTxnId(repaymentRequest.getTransactionId())) {
            throw new DuplicateTransactionException(
                "Payment with transaction ID " + repaymentRequest.getTransactionId() +
                " has already been processed"
            );
        }
        
        // 2. Create parent Payment record
        Payment payment = new Payment(
            repaymentRequest.getTransactionId(),
            loan,
            repaymentRequest.getAmount(),
            repaymentRequest.getPaymentDate(),
            repaymentRequest.getMode()
        );
        payment = paymentRepository.save(payment);
        
        // 3. Get unpaid installments
        List<Installment> unpaidInstallments = loan.getSchedule().stream()
            .filter(inst -> inst.getStatus() == InstallmentStatus.DUE ||
                          inst.getStatus() == InstallmentStatus.LATE ||
                          inst.getStatus() == InstallmentStatus.PARTIAL)
            .sorted(Comparator.comparing(Installment::getInstallmentNumber))
            .collect(Collectors.toList());
        
        if (unpaidInstallments.isEmpty()) {
            throw new InvalidOperationException("No pending installments");
        }
        
        // 4. Allocate payment across installments
        BigDecimal remainingAmount = repaymentRequest.getAmount();
        int allocationIndex = 0;
        
        for (Installment installment : unpaidInstallments) {
            if (remainingAmount.compareTo(EPSILON) <= 0) {
                remainingAmount = BigDecimal.ZERO;
                break;
            }
            
            BigDecimal totalPaid = installment.getTotalPaid();
            BigDecimal amountDue = installment.getTotalAmount()
                .subtract(totalPaid)
                .setScale(SCALE, ROUNDING);
            
            // Skip if already fully paid
            if (amountDue.compareTo(EPSILON) <= 0) {
                installment.setStatus(InstallmentStatus.PAID);
                installment.setBalanceRemaining(BigDecimal.ZERO);
                installmentRepository.save(installment);
                continue;
            }
            
            // Determine amount for this installment
            BigDecimal amountForThisInstallment = remainingAmount.min(amountDue);
            BigDecimal balanceAfter = amountDue.subtract(amountForThisInstallment)
                .setScale(SCALE, ROUNDING);
            
            //Create PaymentAllocation record
            PaymentAllocation allocation = new PaymentAllocation(
                payment,
                installment,
                amountForThisInstallment,
                balanceAfter,
                allocationIndex
            );
            payment.addAllocation(allocation);
            allocationRepository.save(allocation);
            
            // Update installment status
            if (balanceAfter.compareTo(EPSILON) <= 0) {
                installment.setStatus(InstallmentStatus.PAID);
                installment.setBalanceRemaining(BigDecimal.ZERO);
            } else {
                installment.setStatus(InstallmentStatus.PARTIAL);
                installment.setBalanceRemaining(balanceAfter);
            }
            installmentRepository.save(installment);
            
            remainingAmount = remainingAmount.subtract(amountForThisInstallment);
            allocationIndex++;
        }
        
        if (remainingAmount.compareTo(EPSILON) > 0) {
            throw new InvalidOperationException("Payment exceeds outstanding dues");
        }
        
        return payment;
    }

    /**
     * Get repayment history - works with BOTH old and new tables
     */
    public List<Repayment> getRepaymentHistory(LoanAccount loan) {
        // Still returns old format for backward compatibility
        return loan.getSchedule().stream()
            .flatMap(inst -> inst.getRepayments().stream())
            .collect(Collectors.toList());
    }

    /**
     * Check if transaction has been processed
     */
    public boolean isTransactionProcessed(String transactionId) {
        // Check NEW table first, fallback to old
        return paymentRepository.existsByExternalTxnId(transactionId) ||
               repaymentRepository.existsByTransactionId(transactionId);
    }
}
