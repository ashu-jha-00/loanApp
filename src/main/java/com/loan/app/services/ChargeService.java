package com.loan.app.services;

import com.loan.app.entities.Charge;
import com.loan.app.entities.Installment;
import com.loan.app.entities.LoanAccount;
import com.loan.app.enums.ChargeType;
import com.loan.app.enums.InstallmentStatus;
import com.loan.app.exceptions.InvalidOperationException;
import com.loan.app.exceptions.ResourceNotFoundException;
import com.loan.app.repositories.ChargeRepository;
import com.loan.app.repositories.InstallmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ChargeService {

    @Autowired
    private ChargeRepository chargeRepository;

    @Autowired
    private InstallmentRepository installmentRepository;

    private static final BigDecimal LATE_FEE_PERCENTAGE = new BigDecimal("0.02"); // 2%
    private static final BigDecimal FORECLOSURE_CHARGE_PERCENTAGE = new BigDecimal("0.04"); // 4%
    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    /**
     * Apply late fee for a specific installment
     */
    @Transactional
    public Charge applyLateFees(LoanAccount loan, int installmentNumber) {
        Installment installment = installmentRepository
                .findByLoanAccountIdAndInstallmentNumber(loan.getId(), installmentNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Installment not found"));

        // Check if installment is overdue
        if (installment.getStatus() != InstallmentStatus.DUE &&
                installment.getStatus() != InstallmentStatus.LATE) {
            throw new InvalidOperationException("Late fee can only be applied to unpaid installments");
        }

        LocalDate today = LocalDate.now();
        if (installment.getDueDate().isAfter(today) || installment.getDueDate().isEqual(today)) {
            throw new InvalidOperationException("Installment is not yet overdue");
        }

        // Mark installment as LATE
        installment.setStatus(InstallmentStatus.LATE);
        installmentRepository.save(installment);

        // Calculate late fee
        BigDecimal lateFeeAmount = installment.getTotalAmount()
                .multiply(LATE_FEE_PERCENTAGE)
                .setScale(SCALE, ROUNDING);

        Charge charge = new Charge(ChargeType.LATE_FEE, lateFeeAmount, today);
        loan.addCharge(charge);

        return chargeRepository.save(charge);
    }

    /**
     * Apply foreclosure charge
     */
    @Transactional
    public Charge applyForeclosureCharge(LoanAccount loan, LocalDate foreclosureDate) {
        // Calculate outstanding principal
        BigDecimal outstandingPrincipal = BigDecimal.ZERO;
        for (Installment installment : loan.getSchedule()) {
            if (installment.getStatus() != InstallmentStatus.PAID) {
                outstandingPrincipal = outstandingPrincipal.add(installment.getPrincipalComponent());
            }
        }

        // Calculate foreclosure charge
        BigDecimal foreclosureAmount = outstandingPrincipal
                .multiply(FORECLOSURE_CHARGE_PERCENTAGE)
                .setScale(SCALE, ROUNDING);

        Charge charge = new Charge(ChargeType.FORECLOSURE, foreclosureAmount, foreclosureDate);
        loan.addCharge(charge);

        return chargeRepository.save(charge);
    }

    /**
     * Auto-apply late fees for all overdue installments (can be scheduled)
     */
    @Transactional
    public void autoApplyLateFees() {
        LocalDate today = LocalDate.now();
        List<Installment> overdueInstallments = installmentRepository
                .findByDueDateBeforeAndStatus(today, InstallmentStatus.DUE);

        for (Installment installment : overdueInstallments) {
            // Check if grace period (e.g., 5 days) has passed
            long daysOverdue = ChronoUnit.DAYS.between(installment.getDueDate(), today);
            if (daysOverdue > 5) {
                installment.setStatus(InstallmentStatus.LATE);
                installmentRepository.save(installment);

                BigDecimal lateFeeAmount = installment.getTotalAmount()
                        .multiply(LATE_FEE_PERCENTAGE)
                        .setScale(SCALE, ROUNDING);
                Charge charge = new Charge(ChargeType.LATE_FEE, lateFeeAmount, today);
                installment.getLoanAccount().addCharge(charge);
                chargeRepository.save(charge);
            }
        }
    }
}